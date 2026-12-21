package com.example.crawler.service;

import com.example.crawler.entity.ContactData;
import com.example.crawler.entity.CrawlTask;
import com.example.crawler.repository.ContactDataRepository;
import com.example.crawler.repository.CrawlTaskRepository;
import com.example.crawler.websocket.CrawlWebSocketHandler;
import tools.jackson.databind.ObjectMapper;  // ← ИСПРАВЛЕНО: Jackson 3.x для Spring Boot 4
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;

@Service
public class CrawlerService {
    private static final Logger log = LoggerFactory.getLogger(CrawlerService.class);

    private final CrawlTaskRepository taskRepository;
    private final ContactDataRepository contactRepository;
    private final ParsingService parsingService;
    private final WebClient webClient;
    private final ExecutorService executorService;
    private final MeterRegistry meterRegistry;
    private final CrawlWebSocketHandler webSocketHandler;
    private final ObjectMapper objectMapper;

    @Value("${crawler.simulated-delay:0}")
    private long simulatedDelayMs;

    private final Counter successCounter;
    private final Counter errorCounter;
    private final Counter contactsSavedCounter;
    private final Timer parsingTimer;

    public CrawlerService(CrawlTaskRepository taskRepository,
                          ContactDataRepository contactRepository,
                          ParsingService parsingService,
                          WebClient.Builder webClientBuilder,
                          @Qualifier("crawlerExecutor") ExecutorService executorService,
                          MeterRegistry meterRegistry,
                          CrawlWebSocketHandler webSocketHandler,
                          ObjectMapper objectMapper) {
        this.taskRepository = taskRepository;
        this.contactRepository = contactRepository;
        this.parsingService = parsingService;
        this.webClient = webClientBuilder.build();
        this.executorService = executorService;
        this.meterRegistry = meterRegistry;
        this.webSocketHandler = webSocketHandler;
        this.objectMapper = objectMapper;

        this.successCounter = Counter.builder("crawler.pages.processed")
                .tag("status", "success").register(meterRegistry);
        this.errorCounter = Counter.builder("crawler.pages.processed")
                .tag("status", "error").register(meterRegistry);
        this.contactsSavedCounter = Counter.builder("crawler.contacts.saved").register(meterRegistry);
        this.parsingTimer = Timer.builder("crawler.parsing.time").register(meterRegistry);
    }

    public Long startCrawling(String startUrl) {
        CrawlTask newTask = new CrawlTask();
        newTask.setStartUrl(startUrl);
        newTask.setStatus(CrawlTask.Status.RUNNING);
        newTask.setCreatedAt(LocalDateTime.now());
        CrawlTask savedTask = taskRepository.save(newTask);

        log.info("Инициирован запуск краулинга для URL: {}, taskId={}", startUrl, savedTask.getId());

        Set<String> localVisitedUrls = ConcurrentHashMap.newKeySet();

        executorService.submit(() -> {
            log.info("Поток [{}] начал выполнение задачи краулинга для: {}",
                    Thread.currentThread().getName(), startUrl);

            try {
                if (simulatedDelayMs > 0) {
                    log.info("Имитация задержки {} мс перед началом краулинга", simulatedDelayMs);
                    Thread.sleep(simulatedDelayMs);
                }

                processUrl(startUrl, savedTask, localVisitedUrls);

                savedTask.setStatus(CrawlTask.Status.COMPLETED);
                savedTask.setCompletedAt(LocalDateTime.now());
                taskRepository.save(savedTask);

                sendWebSocketResult(savedTask, "COMPLETED", "Краулинг завершён успешно");

                log.info("Поток [{}] завершил задачу краулинга для: {}",
                        Thread.currentThread().getName(), startUrl);

            } catch (Exception e) {
                log.error("КРИТИЧЕСКАЯ ОШИБКА в задаче краулинга: {}", e.getMessage(), e);

                savedTask.setStatus(CrawlTask.Status.FAILED);
                savedTask.setCompletedAt(LocalDateTime.now());
                taskRepository.save(savedTask);

                sendWebSocketResult(savedTask, "FAILED", e.getMessage());
            }
        });

        return savedTask.getId();
    }

    public Map<String, Object> getTaskStatus(Long taskId) {
        Map<String, Object> result = new HashMap<>();
        CrawlTask task = taskRepository.findById(taskId).orElse(null);

        if (task == null) {
            result.put("error", "Задача не найдена");
            return result;
        }

        result.put("id", task.getId());
        result.put("status", task.getStatus().name());
        result.put("startUrl", task.getStartUrl());
        result.put("createdAt", task.getCreatedAt());
        result.put("completedAt", task.getCompletedAt());
        result.put("contactsCount", task.getContacts() != null ? task.getContacts().size() : 0);

        return result;
    }

    private void sendWebSocketResult(CrawlTask task, String event, String message) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("event", event);
            payload.put("taskId", task.getId());
            payload.put("status", task.getStatus().name());
            payload.put("message", message);
            payload.put("contactsCount", task.getContacts() != null ? task.getContacts().size() : 0);
            payload.put("timestamp", LocalDateTime.now().toString());

            String json = objectMapper.writeValueAsString(payload);
            webSocketHandler.sendToAll(json);
            log.info("WebSocket: отправлено сообщение для taskId={}: {}", task.getId(), json);
        } catch (Exception e) {
            log.error("Ошибка отправки WebSocket сообщения: {}", e.getMessage());
        }
    }

    private void processUrl(String url, CrawlTask task, Set<String> visitedUrls) {
        if (!visitedUrls.add(url)) {
            log.debug("URL уже посещен, пропускаем: {}", url);
            return;
        }

        log.info("Начинаем обработку URL: {}", url);
        try {
            String html = webClient.get().uri(url)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(5))
                    .onErrorReturn("ERROR")
                    .block();

            if (html == null || "ERROR".equals(html)) {
                log.warn("Не удалось получить HTML или таймаут для: {}", url);
                errorCounter.increment();
                return;
            }

            log.debug("HTML получен успешно. Длина: {} символов.", html.length());

            Document doc = parsingTimer.record(() -> parsingService.parseHtml(html));

            Set<String> emails = parsingService.extractEmails(html);
            log.info("На странице {} найдено email-адресов: {}", url, emails.size());

            Set<String> phones = parsingService.extractPhones(html);
            log.info("На странице {} найдено телефонов: {}", url, phones.size());

            for (String email : emails) {
                saveContact(task, url, "EMAIL", email);
            }
            for (String phone : phones) {
                saveContact(task, url, "PHONE", phone);
            }

            Set<String> links = parsingService.extractLinks(doc, url);
            log.info("Найдено внутренних ссылок для дальнейшего обхода: {}", links.size());

            for (String link : links) {
                if (visitedUrls.size() < 100) {
                    processUrl(link, task, visitedUrls);
                }
            }

            successCounter.increment();
            log.info("Обработка URL завершена успешно: {}", url);

        } catch (Exception e) {
            log.error("КРИТИЧЕСКАЯ ОШИБКА при обработке URL {}: {}", url, e.getMessage(), e);
            errorCounter.increment();
        }
    }

    private void saveContact(CrawlTask task, String sourceUrl, String contactType, String contactValue) {
        log.debug("Сохраняем в БД: {} = {}", contactType, contactValue);
        ContactData contact = new ContactData();
        contact.setTask(task);
        contact.setSourceUrl(sourceUrl);
        contact.setContactType(contactType);
        contact.setContactValue(contactValue);
        contact.setFoundAt(LocalDateTime.now());
        contactRepository.save(contact);
        contactsSavedCounter.increment();
    }
}