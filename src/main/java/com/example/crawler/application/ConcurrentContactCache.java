package com.example.crawler.application;

import com.example.crawler.domain.Contact;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Потокобезопасный кэш контактов БЕЗ synchronized.
 * Использует ConcurrentHashMap + CopyOnWriteArrayList —
 * lock-free чтение, lock-free запись.
 *
 * Сравнение с synchronized-версией:
 * - synchronized: 1 поток держит монитор, остальные ждут
 * - ConcurrentHashMap: сегменты, параллельная запись
 * - CopyOnWriteArrayList: snapshot-итератор, нет ConcurrentModificationException
 */
public class ConcurrentContactCache {

    private final ConcurrentHashMap<String, Contact> byKey = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<Contact> allContacts = new CopyOnWriteArrayList<>();
    private final AtomicInteger savedCount = new AtomicInteger(0);

    /**
     * Сохранить контакт (потокобезопасно, без synchronized).
     * Ключ = type:value (уникальный).
     */
    public void save(Contact contact) {
        String key = contact.getType() + ":" + contact.getValue();
        Contact previous = byKey.putIfAbsent(key, contact);
        if (previous == null) {
            allContacts.add(contact);
            savedCount.incrementAndGet();
        }
    }

    public List<Contact> findAll() {
        return List.copyOf(allContacts);
    }

    public int getSavedCount() {
        return savedCount.get();
    }

    public void clear() {
        byKey.clear();
        allContacts.clear();
        savedCount.set(0);
    }
}