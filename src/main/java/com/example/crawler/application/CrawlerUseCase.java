package com.example.crawler.application;

import com.example.crawler.domain.Contact;
import com.example.crawler.domain.ContactStorage;
import com.example.crawler.domain.UrlSource;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.concurrent.TimeUnit;

/**
 * Use Case — бизнес-логика краулинга.
 * Использует ТОЛЬКО порты (UrlSource, ContactStorage).
 * НЕ знает об адаптерах (файл, REST, БД, консоль).
 */
public class CrawlerUseCase {

    private final UrlSource urlSource;
    private final ContactStorage contactStorage;
    private final MeterRegistry meterRegistry;
    private final Tracer tracer;

    // Метрики Micrometer
    private final Timer parsingTimer;
    private final Counter successCounter;
    private final Counter errorCounter;
    private final Counter recordsSavedCounter;

    // Паттерны для поиска email и телефона
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("(\\+7|8)[\\s\\-]?\\(?\\d{3}\\)?[\\s\\-]?\\d{3}[\\s\\-]?\\d{2}[\\s\\-]?\\d{2}");

    public CrawlerUseCase(UrlSource urlSource,
                          ContactStorage contactStorage,
                          MeterRegistry meterRegistry,
                          Tracer tracer) {
        this.urlSource = urlSource;
        this.contactStorage = contactStorage;
        this.meterRegistry = meterRegistry;
        this.tracer = tracer;

        // Регистрируем метрики
        this.parsingTimer = Timer.builder("crawler.parsing.time")
                .description("Время парсинга URL")
                .register(meterRegistry);

        this.successCounter = Counter.builder("crawler.pages.processed")
                .tag("status", "success")
                .register(meterRegistry);

        this.errorCounter = Counter.builder("crawler.pages.processed")
                .tag("status", "error")
                .register(meterRegistry);

        this.recordsSavedCounter = Counter.builder("crawler.contacts.saved")
                .description("Контактов сохранено в БД")
                .register(meterRegistry);
    }

    /**
     * Главный сценарий: получить URL → спарсить контакты → сохранить.
     * Обёрнут в OpenTelemetry спаны для трейсинга.
     */
    public List<Contact> crawlAndSave() {
        // Корневой спан
        Span rootSpan = tracer.spanBuilder("crawlAndSave").startSpan();
        try (Scope rootScope = rootSpan.makeCurrent()) {

            // Этап 1: получение списка URL
            Span urlsSpan = tracer.spanBuilder("fetchUrls").startSpan();
            List<String> urls;
            try {
                urls = urlSource.fetchUrls();
                urlsSpan.setAttribute("url.count", urls.size());
            } finally {
                urlsSpan.end();
            }

            List<Contact> allContacts = new ArrayList<>();

            for (String url : urls) {
                // Этап 2: получение HTML
                Span fetchSpan = tracer.spanBuilder("fetchHtml")
                        .setAttribute("url", url)
                        .startSpan();
                String html;
                try {
                    html = fetchHtml(url);
                } finally {
                    fetchSpan.end();
                }

                // Этап 3: парсинг контактов
                long startNanos = System.nanoTime();
                boolean success = false;
                int savedCount = 0;
                Span parseSpan = tracer.spanBuilder("parseContacts")
                        .setAttribute("url", url)
                        .startSpan();
                try {
                    List<Contact> contacts = parseContacts(html, url);
                    for (Contact contact : contacts) {
                        contactStorage.save(contact);
                        savedCount++;
                    }
                    allContacts.addAll(contacts);
                    success = true;
                    parseSpan.setAttribute("contacts.found", contacts.size());
                } catch (Exception e) {
                    parseSpan.setStatus(StatusCode.ERROR, e.getMessage());
                } finally {
                    long durationNanos = System.nanoTime() - startNanos;
                    parsingTimer.record(durationNanos, TimeUnit.NANOSECONDS);
                    if (success) {
                        successCounter.increment();
                    } else {
                        errorCounter.increment();
                    }
                    recordsSavedCounter.increment(savedCount);
                    parseSpan.end();
                }
            }

            // Этап 4: возврат всех контактов
            Span findAllSpan = tracer.spanBuilder("findAllContacts").startSpan();
            List<Contact> result;
            try {
                result = contactStorage.findAll();
                findAllSpan.setAttribute("contacts.total", result.size());
            } finally {
                findAllSpan.end();
            }

            rootSpan.setAttribute("urls.processed", urls.size());
            return result;

        } finally {
            rootSpan.end();
        }
    }

    /**
     * Получить все контакты из хранилища.
     */
    public List<Contact> getAllContacts() {
        return contactStorage.findAll();
    }

    /**
     * Имитация получения HTML.
     */
    private String fetchHtml(String url) {
        return "<html>" +
                "<body>" +
                "<p>Email: info@example.com</p>" +
                "<p>Phone: +7 (495) 123-45-67</p>" +
                "<p>Support: support@test.ru</p>" +
                "</body>" +
                "</html>";
    }

    /**
     * Парсинг контактов из HTML.
     */
    /**
     * Оптимизированный парсинг: предзаданный размер ArrayList (10)
     * — избегаем 2-3 реаллокаций внутреннего массива при росте.
     */
    private List<Contact> parseContacts(String html, String sourceUrl) {
        List<Contact> contacts = new ArrayList<>(10);  // ← изменил
        Matcher emailMatcher = EMAIL_PATTERN.matcher(html);
        while (emailMatcher.find()) {
            contacts.add(new Contact(sourceUrl, "EMAIL", emailMatcher.group()));
        }

        Matcher phoneMatcher = PHONE_PATTERN.matcher(html);
        while (phoneMatcher.find()) {
            contacts.add(new Contact(sourceUrl, "PHONE", phoneMatcher.group()));
        }

        return contacts;
    }
}