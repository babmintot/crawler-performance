package com.example.crawler.domain;

import java.util.List;

/**
 * Входной порт (Port) — интерфейс получения URL для краулинга.
 * Ядро НЕ знает, откуда берутся URL: из файла, REST API или хардкода.
 */
public interface UrlSource {
    List<String> fetchUrls();
}