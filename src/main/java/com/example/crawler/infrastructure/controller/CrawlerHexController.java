package com.example.crawler.infrastructure.controller;

import com.example.crawler.application.CrawlerUseCase;
import com.example.crawler.domain.Contact;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST-адаптер для Hexagonal Architecture.
 * Принимает HTTP-запросы и делегирует обработку Use Case.
 */
@RestController
@RequestMapping("/api/hex")
public class CrawlerHexController {

    private final CrawlerUseCase crawlerUseCase;

    public CrawlerHexController(CrawlerUseCase crawlerUseCase) {
        this.crawlerUseCase = crawlerUseCase;
    }

    /**
     * POST /api/hex/crawl — запуск краулинга и получение результатов.
     */
    @PostMapping("/crawl")
    public ResponseEntity<List<Contact>> crawl() {
        List<Contact> results = crawlerUseCase.crawlAndSave();
        return ResponseEntity.ok(results);
    }

    /**
     * GET /api/hex/contacts — получение всех сохранённых контактов.
     */
    @GetMapping("/contacts")
    public ResponseEntity<List<Contact>> getContacts() {
        List<Contact> contacts = crawlerUseCase.getAllContacts();
        return ResponseEntity.ok(contacts);
    }
}