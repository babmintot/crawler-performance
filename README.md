# Crawler Performance — Итоговое задание

**Дисциплина:** Управление производительностью приложений  
**Вариант 1:** Краулер контактных данных  
**Студент:** Петров Валерий Владимирович  
**Преподаватель:** Василий Москалев  
**Дата:** 17.12.2026

---

##  Материалы для проверки

| Артефакт | Ссылка |
|---|---|
|  **Отчёт** (Google Docs) | [Открыть](https://docs.google.com/document/d/1MpT04bWk3pTX1LSP5eNX2jPZ7MwXp09QJcSRt6XkfR4/edit?usp=sharing) |
|  **Презентация** (Яндекс.Диск) | [Открыть](https://disk.360.yandex.ru/d/vdAoB6nR40L_Hg) |


---

##  Стек

- Spring Boot 4.0.8, Java 21 (Axiom JDK 21.0.9)
- H2 in-memory (профиль caffeine)
- Micrometer + Prometheus + Grafana — метрики (Шаг 1)
- Apache JMeter 5.6.3 — нагрузка 50 потоков (Шаг 2)
- VisualVM 2.2.2 — thread dump / heap dump (Шаг 2)
- JMH 1.37 — бенчмарки парсинга (Шаг 2)
- OpenTelemetry + Jaeger — трейсинг (Шаг 5)

---

##  Запуск

```bash
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=caffeine
```

## Эндпоинты

POST /api/hex/crawl — запуск краулинга
GET /api/hex/contacts — список контактов
GET /actuator/health — health check
GET /actuator/prometheus — метрики Micrometer
GET /actuator/threaddump — дамп потоков

## Результаты

| Метрика | Значение |
|---|---|
| Latency (прогретое, 50 потоков) | 1 мс |
| Throughput | 51.5 req/sec |
| Ошибки | 0.00% |
| GC overhead | 0.005% времени |
| Cold start деградация | ×531 |
| P50 парсинга | 28 мс |


## Шаги задания

## Шаг 1. Метрики (Micrometer + Prometheus + Grafana)
4 кастомные метрики: crawler.parsing.time, crawler.pages.processed, crawler.contacts.saved, http.server.requests
P50 парсинга ≈ 28 мс, 0 ошибок, 4 контакта в БД

## Шаг 2. Нагрузочное тестирование и профилирование
JMeter: 50 потоков × 10 циклов = 500 запросов
Cold start ×531 хуже прогретого (531 мс → 1 мс)
VisualVM heap dump: byte[] 36.8%, String 6.9% (Compact Strings JEP 254)
JMH: forLoop выбран (stdev 55 мкс vs Stream ±2008 мкс)

## Шаг 3. Анализ GC (G1GC)
7 Young GC за 10 мин, суммарная пауза 28 мс = 0.005% времени
Узкое место — строки (byte[] 36.8% heap), а не GC

## Шаг 4. Оптимизации
@EntityGraph (устранение N+1)
@Index ×3 (O(N) → O(log N))
ArrayList<>(10) (меньше аллокаций)
ConcurrentContactCache (ConcurrentHashMap)
@Transactional (декларативные транзакции)
Результат: Throughput 51.0 → 51.5 req/sec, 0% ошибок

## Шаг 5. OpenTelemetry + Jaeger

20 спанов, глубина 3, 16.75 мс
Парсинг: 67% (CPU-bound), Чтение БД: 22%, Запись БД: 10% (I/O-bound)
---
 
## Структура проекта

```
src/main/java/com/example/crawler/
├── application/          # Ядро: CrawlerUseCase, ConcurrentContactCache
├── benchmark/            # JMH: ParsingBenchmark, DbBenchmarkService
├── config/               # Конфигурации (ThreadPool, RestTemplate, WebSocket)
├── controller/           # REST-контроллеры
├── domain/               # Domain-модели (Contact, UrlSource, ContactStorage)
├── dto/                  # DTO
├── entity/               # JPA-сущности с @Index
├── infrastructure/       # Адаптеры (гексагональная архитектура)
├── metrics/              # CrawlerMetrics (Micrometer)
├── mongo/                # MongoDB-репозиторий
├── repository/           # JPA-репозитории с @EntityGraph
├── service/              # Сервисы (CrawlerService, ParsingService)
└── websocket/            # WebSocket-обработчик
```
