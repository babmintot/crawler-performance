package com.example.crawler.mongo;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ContactMongoRepository extends MongoRepository<ContactDocument, String> {

    ContactDocument findByContactValue(String contactValue);

    List<ContactDocument> findByContactType(String contactType);

    List<ContactDocument> findByFoundAtAfter(LocalDateTime date);

    List<ContactDocument> findByContactTypeAndFoundAtAfter(String contactType, LocalDateTime date);
}