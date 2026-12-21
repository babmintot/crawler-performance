package com.example.crawler.infrastructure.adapter.output;

import com.example.crawler.domain.Contact;
import com.example.crawler.domain.ContactStorage;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Выходной адаптер: сохраняет контакты в памяти и выводит в консоль.
 * Реализует порт ContactStorage из domain-слоя.
 * Используется для тестирования без БД.
 */
@Component
public class ConsoleContactStorage implements ContactStorage {

    private final List<Contact> storage = new ArrayList<>();

    @Override
    public void save(Contact contact) {
        storage.add(contact);
        System.out.println("[CONSOLE ADAPTER] Сохранён контакт: " + contact);
    }

    @Override
    public List<Contact> findAll() {
        System.out.println("[CONSOLE ADAPTER] Запрошены все контакты. Найдено: " + storage.size());
        return new ArrayList<>(storage);
    }

    public void clear() {
        storage.clear();
        System.out.println("[CONSOLE ADAPTER] Хранилище очищено");
    }
}