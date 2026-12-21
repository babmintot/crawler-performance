package com.example.crawler.mongo;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;

@Document(collection = "contacts")
public class ContactDocument {

    @Id
    private String id;

    @Indexed
    private String sourceUrl;

    @Indexed
    @Field("contact_type")
    private String contactType;

    @Indexed
    @Field("contact_value")
    private String contactValue;

    @Indexed
    @Field("found_at")
    private LocalDateTime foundAt;

    public ContactDocument() {}

    public ContactDocument(String sourceUrl, String contactType,
                           String contactValue, LocalDateTime foundAt) {
        this.sourceUrl = sourceUrl;
        this.contactType = contactType;
        this.contactValue = contactValue;
        this.foundAt = foundAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }

    public String getContactType() { return contactType; }
    public void setContactType(String contactType) { this.contactType = contactType; }

    public String getContactValue() { return contactValue; }
    public void setContactValue(String contactValue) { this.contactValue = contactValue; }

    public LocalDateTime getFoundAt() { return foundAt; }
    public void setFoundAt(LocalDateTime foundAt) { this.foundAt = foundAt; }
}