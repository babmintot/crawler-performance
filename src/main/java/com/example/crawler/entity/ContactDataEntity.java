package com.example.crawler.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "contact_data",
        indexes = {
                @Index(name = "idx_contact_type", columnList = "contactType"),
                @Index(name = "idx_contact_value", columnList = "contactValue"),
                @Index(name = "idx_contact_found_at", columnList = "foundAt")
        })
public class ContactDataEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String sourceUrl;

    @Column(nullable = false)
    private String contactType;

    @Column(nullable = false, length = 1000)
    private String contactValue;

    @Column(nullable = false)
    private LocalDateTime foundAt;

    // Геттеры и сеттеры
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public String getContactType() { return contactType; }
    public void setContactType(String contactType) { this.contactType = contactType; }
    public String getContactValue() { return contactValue; }
    public void setContactValue(String contactValue) { this.contactValue = contactValue; }
    public LocalDateTime getFoundAt() { return foundAt; }
    public void setFoundAt(LocalDateTime foundAt) { this.foundAt = foundAt; }
}