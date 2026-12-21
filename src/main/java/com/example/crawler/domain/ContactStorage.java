package com.example.crawler.domain;

import java.util.List;

/**
 * Выходной порт (Port) — интерфейс сохранения контактов.
 * Ядро НЕ знает, как сохраняются данные: в БД, файл или консоль.
 */
public interface ContactStorage {
    void save(Contact contact);
    List<Contact> findAll();
}