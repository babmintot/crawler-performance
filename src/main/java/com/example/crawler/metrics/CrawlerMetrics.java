package com.example.crawler.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;
import java.util.concurrent.TimeUnit;

/**
 * Кастомные метрики для парсинга.
 * Измеряем: время парсинга, успех/ошибку, количество записей в БД.
 */
@Component
public class CrawlerMetrics {

    private final Timer parsingTimer;
    private final Counter successCounter;
    private final Counter errorCounter;
    private final Counter recordsSavedCounter;

    public CrawlerMetrics(MeterRegistry registry) {
        this.parsingTimer = Timer.builder("crawler.parsing.time")
                .description("Время парсинга одного URL")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(registry);

        this.successCounter = Counter.builder("crawler.parsing.success")
                .description("Успешные парсинги")
                .register(registry);

        this.errorCounter = Counter.builder("crawler.parsing.error")
                .description("Ошибочные парсинги")
                .register(registry);

        this.recordsSavedCounter = Counter.builder("crawler.records.saved")
                .description("Записей, сохранённых в БД")
                .register(registry);
    }

    public void recordParsing(long durationMs, boolean success, int recordsCount) {
        parsingTimer.record(durationMs, TimeUnit.MILLISECONDS);

        if (success) {
            successCounter.increment();
        } else {
            errorCounter.increment();
        }

        recordsSavedCounter.increment(recordsCount);
    }
}