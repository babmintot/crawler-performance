package com.example.crawler.infrastructure.adapter.output;

import com.example.crawler.domain.Contact;
import com.example.crawler.domain.ContactStorage;
import com.example.crawler.entity.ContactDataEntity;
import com.example.crawler.repository.ContactDataJpaRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
@Primary  // ← ДОБАВЛЕНО: используется по умолчанию
public class JpaContactStorage implements ContactStorage {

    private final ContactDataJpaRepository jpaRepository;

    public JpaContactStorage(ContactDataJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void save(Contact contact) {
        ContactDataEntity entity = new ContactDataEntity();
        entity.setSourceUrl(contact.getSourceUrl());
        entity.setContactType(contact.getType());
        entity.setContactValue(contact.getValue());
        entity.setFoundAt(contact.getFoundAt());
        jpaRepository.save(entity);
    }

    @Override
    public List<Contact> findAll() {
        return jpaRepository.findAll().stream()
                .map(entity -> new Contact(
                        entity.getSourceUrl(),
                        entity.getContactType(),
                        entity.getContactValue()
                ))
                .collect(Collectors.toList());
    }
}