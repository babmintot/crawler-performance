package com.example.crawler.infrastructure.adapter.input;

import com.example.crawler.domain.UrlSource;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;

/**
 * Входной адаптер: получает URL через REST API.
 * Реализует порт UrlSource из domain-слоя.
 */
@Component
public class RestUrlSource implements UrlSource {

    private final RestTemplate restTemplate;

    public RestUrlSource(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public List<String> fetchUrls() {
        try {
            String response = restTemplate.getForObject("http://localhost:8080/api/urls", String.class);
            if (response != null) {
                return Arrays.asList(response.split(","));
            }
        } catch (Exception e) {
            System.err.println("REST API недоступен: " + e.getMessage());
        }
        return List.of("http://localhost:8080/api/test-page");
    }
}