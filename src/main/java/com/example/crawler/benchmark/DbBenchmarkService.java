package com.example.crawler.benchmark;

import com.example.crawler.entity.ContactDataEntity;
import com.example.crawler.mongo.ContactDocument;
import com.example.crawler.mongo.ContactMongoRepository;
import com.example.crawler.repository.ContactDataJpaRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DbBenchmarkService {

    private final ContactDataJpaRepository jpaRepository;
    private final ContactMongoRepository mongoRepository;

    public DbBenchmarkService(ContactDataJpaRepository jpaRepository,
                              ContactMongoRepository mongoRepository) {
        this.jpaRepository = jpaRepository;
        this.mongoRepository = mongoRepository;
    }

    public Map<String, Object> benchmarkSingleInsert() {
        Map<String, Object> result = new HashMap<>();

        long jpaStart = System.nanoTime();
        ContactDataEntity jpaContact = new ContactDataEntity();
        jpaContact.setSourceUrl("http://example.com");
        jpaContact.setContactType("EMAIL");
        jpaContact.setContactValue("bench-single@example.com");
        jpaContact.setFoundAt(LocalDateTime.now());
        jpaRepository.save(jpaContact);
        long jpaTime = System.nanoTime() - jpaStart;

        long mongoStart = System.nanoTime();
        ContactDocument mongoContact = new ContactDocument(
                "http://example.com", "EMAIL",
                "bench-single-mongo@example.com", LocalDateTime.now());
        mongoRepository.save(mongoContact);
        long mongoTime = System.nanoTime() - mongoStart;

        result.put("jpa_insert_ms", jpaTime / 1_000_000.0);
        result.put("mongo_insert_ms", mongoTime / 1_000_000.0);

        return result;
    }

    public Map<String, Object> benchmarkBatchInsert(int count) {
        Map<String, Object> result = new HashMap<>();

        List<ContactDataEntity> jpaList = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ContactDataEntity c = new ContactDataEntity();
            c.setSourceUrl("http://example.com/" + i);
            c.setContactType(i % 2 == 0 ? "EMAIL" : "PHONE");
            c.setContactValue("user" + i + "@example.com");
            c.setFoundAt(LocalDateTime.now());
            jpaList.add(c);
        }

        long jpaStart = System.nanoTime();
        jpaRepository.saveAll(jpaList);
        long jpaTime = System.nanoTime() - jpaStart;

        List<ContactDocument> mongoList = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            mongoList.add(new ContactDocument(
                    "http://example.com/" + i,
                    i % 2 == 0 ? "EMAIL" : "PHONE",
                    "user" + i + "@mongo.com",
                    LocalDateTime.now()));
        }

        long mongoStart = System.nanoTime();
        mongoRepository.saveAll(mongoList);
        long mongoTime = System.nanoTime() - mongoStart;

        result.put("count", count);
        result.put("jpa_batch_ms", jpaTime / 1_000_000.0);
        result.put("jpa_per_record_ms", (jpaTime / 1_000_000.0) / count);
        result.put("mongo_batch_ms", mongoTime / 1_000_000.0);
        result.put("mongo_per_record_ms", (mongoTime / 1_000_000.0) / count);

        return result;
    }

    public Map<String, Object> benchmarkReadByKey() {
        Map<String, Object> result = new HashMap<>();

        String testValue = "read-key-test@example.com";
        ContactDataEntity jpa = new ContactDataEntity();
        jpa.setContactValue(testValue);
        jpa.setContactType("EMAIL");
        jpa.setSourceUrl("http://test.com");
        jpa.setFoundAt(LocalDateTime.now());
        jpaRepository.save(jpa);

        ContactDocument mongo = new ContactDocument(
                "http://test.com", "EMAIL", testValue + "-mongo", LocalDateTime.now());
        mongoRepository.save(mongo);

        long jpaStart = System.nanoTime();
        jpaRepository.findFirstByValue(testValue);
        long jpaTime = System.nanoTime() - jpaStart;

        long mongoStart = System.nanoTime();
        mongoRepository.findByContactValue(testValue + "-mongo");
        long mongoTime = System.nanoTime() - mongoStart;

        result.put("jpa_read_ms", jpaTime / 1_000_000.0);
        result.put("mongo_read_ms", mongoTime / 1_000_000.0);

        return result;
    }

    public Map<String, Object> benchmarkReadWithFilter() {
        Map<String, Object> result = new HashMap<>();

        List<ContactDataEntity> jpaList = new ArrayList<>();
        List<ContactDocument> mongoList = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            ContactDataEntity j = new ContactDataEntity();
            j.setContactType(i % 2 == 0 ? "EMAIL" : "PHONE");
            j.setContactValue("filter" + i + "@example.com");
            j.setSourceUrl("http://test.com");
            j.setFoundAt(LocalDateTime.now().minusHours(i));
            jpaList.add(j);

            mongoList.add(new ContactDocument(
                    "http://test.com",
                    i % 2 == 0 ? "EMAIL" : "PHONE",
                    "filter" + i + "@mongo.com",
                    LocalDateTime.now().minusHours(i)));
        }
        jpaRepository.saveAll(jpaList);
        mongoRepository.saveAll(mongoList);

        long jpaStart = System.nanoTime();
        jpaRepository.findAllByType("EMAIL");
        long jpaTime = System.nanoTime() - jpaStart;

        long mongoStart = System.nanoTime();
        mongoRepository.findByContactType("EMAIL");
        long mongoTime = System.nanoTime() - mongoStart;

        result.put("jpa_filter_ms", jpaTime / 1_000_000.0);
        result.put("mongo_filter_ms", mongoTime / 1_000_000.0);

        return result;
    }

    public Map<String, Object> runFullBenchmark() {
        Map<String, Object> fullResult = new HashMap<>();
        fullResult.put("single_insert", benchmarkSingleInsert());
        fullResult.put("batch_insert_100", benchmarkBatchInsert(100));
        fullResult.put("batch_insert_1000", benchmarkBatchInsert(1000));
        fullResult.put("read_by_key", benchmarkReadByKey());
        fullResult.put("read_with_filter", benchmarkReadWithFilter());
        return fullResult;
    }
}