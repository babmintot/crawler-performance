package com.example.crawler.infrastructure.adapter.input;

import com.example.crawler.domain.UrlSource;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Component
@Primary  // ← ДОБАВЛЕНО: используется по умолчанию
public class FileUrlSource implements UrlSource {

    @Override
    public List<String> fetchUrls() {
        try {
            Path filePath = Path.of("src/main/resources/urls.txt");
            if (!Files.exists(filePath)) {
                System.out.println("Файл urls.txt не найден, используем URL по умолчанию");
                return List.of("http://localhost:8080/api/test-page");
            }
            return Files.readAllLines(filePath).stream()
                    .filter(line -> !line.isBlank())
                    .toList();
        } catch (IOException e) {
            System.err.println("Ошибка чтения файла: " + e.getMessage());
            return List.of("http://localhost:8080/api/test-page");
        }
    }
}