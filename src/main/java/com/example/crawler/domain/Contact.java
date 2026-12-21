package com.example.crawler.domain;

import java.time.LocalDateTime;

/**
 * Чистая доменная сущность.
 * БЕЗ аннотаций JPA, Spring, Lombok.
 */
public class Contact {
    private String sourceUrl;
    private String type;    // "EMAIL" или "PHONE"
    private String value;
    private LocalDateTime foundAt;

    public Contact() {}

    public Contact(String sourceUrl, String type, String value) {
        this.sourceUrl = sourceUrl;
        this.type = type;
        this.value = value;
        this.foundAt = LocalDateTime.now();
    }

    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }

    public LocalDateTime getFoundAt() { return foundAt; }
    public void setFoundAt(LocalDateTime foundAt) { this.foundAt = foundAt; }

    @Override
    public String toString() {
        return type + ": " + value + " (from " + sourceUrl + ")";
    }
}