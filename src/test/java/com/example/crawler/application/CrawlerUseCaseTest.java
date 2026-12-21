package com.example.crawler.application;

import com.example.crawler.domain.Contact;
import com.example.crawler.domain.ContactStorage;
import com.example.crawler.domain.UrlSource;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Tracer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Юнит-тест ядра (CrawlerUseCase) БЕЗ Spring.
 * Адаптеры заменяются моками — это доказывает, что ядро независимо от инфраструктуры.
 */
class CrawlerUseCaseTest {

    @Mock
    private UrlSource urlSource;

    @Mock
    private ContactStorage contactStorage;

    private CrawlerUseCase crawlerUseCase;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        // ✅ ИСПРАВЛЕНО: передаём 4-й аргумент — noop Tracer
        Tracer tracer = OpenTelemetry.noop().getTracer("test");

        // ✅ ИСПРАВЛЕНО: присваиваем в поле crawlerUseCase (а не в локальную useCase)
        crawlerUseCase = new CrawlerUseCase(urlSource, contactStorage, new SimpleMeterRegistry(), tracer);
    }

    @Test
    void shouldCrawlAndSaveContacts() {
        // Arrange: настраиваем моки
        when(urlSource.fetchUrls()).thenReturn(List.of("http://example.com"));

        List<Contact> expectedContacts = List.of(
                new Contact("http://example.com", "EMAIL", "info@example.com"),
                new Contact("http://example.com", "PHONE", "+7 (495) 123-45-67"),
                new Contact("http://example.com", "EMAIL", "support@test.ru")
        );
        when(contactStorage.findAll()).thenReturn(expectedContacts);

        // Act: вызываем use case
        List<Contact> result = crawlerUseCase.crawlAndSave();

        // Assert: проверяем результат
        assertNotNull(result);
        assertEquals(3, result.size());

        // Verify: проверяем вызовы портов
        verify(urlSource, times(1)).fetchUrls();
        verify(contactStorage, times(3)).save(any(Contact.class));
        verify(contactStorage, times(1)).findAll();
    }

    @Test
    void shouldReturnEmptyListWhenNoUrls() {
        // Arrange
        when(urlSource.fetchUrls()).thenReturn(List.of());
        when(contactStorage.findAll()).thenReturn(List.of());

        // Act
        List<Contact> result = crawlerUseCase.crawlAndSave();

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(contactStorage, never()).save(any(Contact.class));
    }

    @Test
    void shouldGetAllContacts() {
        // Arrange
        List<Contact> contacts = List.of(
                new Contact("http://example.com", "EMAIL", "admin@example.com")
        );
        when(contactStorage.findAll()).thenReturn(contacts);

        // Act
        List<Contact> result = crawlerUseCase.getAllContacts();

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        verify(contactStorage, times(1)).findAll();
    }
}