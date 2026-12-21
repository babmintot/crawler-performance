package com.example.crawler.config;

import com.example.crawler.websocket.CrawlWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final CrawlWebSocketHandler crawlWebSocketHandler;

    public WebSocketConfig(CrawlWebSocketHandler crawlWebSocketHandler) {
        this.crawlWebSocketHandler = crawlWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(crawlWebSocketHandler, "/ws/crawl")
                .setAllowedOrigins("*"); // Разрешаем подключения с любого источника (для локальной разработки)
    }
}