package com.example.crawler.config;

import com.example.crawler.application.CrawlerUseCase;
import com.example.crawler.domain.ContactStorage;
import com.example.crawler.domain.UrlSource;
import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Tracer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HexagonalConfig {

    @Bean
    public CrawlerUseCase crawlerUseCase(UrlSource urlSource,
                                         ContactStorage contactStorage,
                                         MeterRegistry meterRegistry,
                                         OpenTelemetry openTelemetry) {
        // Создаём Tracer вручную из OpenTelemetry
        Tracer tracer = openTelemetry.getTracer("crawler-service");
        return new CrawlerUseCase(urlSource, contactStorage, meterRegistry, tracer);
    }
}