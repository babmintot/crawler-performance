# Crawler Performance — Итоговое задание

**Дисциплина:** Управление производительностью приложений
**Вариант 1:** Краулер контактных данных
**Студент:** Петров Валерий Владимирович
**Преподаватель:** Василий Москалев
**Дата:** 17.12.2026

## Стек
- Spring Boot 4.0.8, Java 21 (Axiom JDK 21.0.9)
- H2 in-memory (профиль caffeine)
- Micrometer + Prometheus + Grafana — метрики (Шаг 1)
- Apache JMeter 5.6.3 — нагрузка 50 потоков (Шаг 2)
- VisualVM 2.2.2 — thread dump / heap dump (Шаг 2)
- JMH 1.37 — бенчмарки парсинга (Шаг 2)
- OpenTelemetry + Jaeger — трейсинг (Шаг 5)

## Запуск
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=caffeine

## Эндпоинты
- POST /api/hex/crawl — запуск краулинга
- GET  /api/hex/contacts — список контактов
- GET  /actuator/health
- GET  /actuator/prometheus
- GET  /actuator/threaddump

## Результаты
| Метрика | Значение |
|---|---|
| Latency (прогретое, 50 потоков) | 1 мс |
| Throughput | 51.5 req/sec |
| Ошибки | 0.00% |
| GC overhead | 0.005% времени |
| Cold start деградация | x531 |

## Оптимизации (Шаг 4)
1. @EntityGraph — устранение N+1
2. @Index (3 индекса) — O(N) → O(log N)
3. ArrayList<>(10) — снижение аллокаций
4. ConcurrentContactCache — ConcurrentHashMap вместо synchronized
5. @Transactional — декларативные транзакции
