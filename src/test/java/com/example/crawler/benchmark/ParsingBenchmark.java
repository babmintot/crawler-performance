package com.example.crawler.benchmark;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * JMH бенчмарк для сравнения трёх подходов к извлечению ссылок из HTML:
 * 1. for-цикл (классический) — O(n)
 * 2. Stream API (последовательный) — O(n)
 * 3. parallelStream (параллельный) — O(n) с накладными расходами ForkJoinPool
 *
 * Адаптировано под проект crawler (метод ParsingService.extractLinks)
 * Запуск: через main() метод или mvn test -Dtest=ParsingBenchmark
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Benchmark)
@Fork(value = 1, warmups = 1)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 2)
@Threads(4)
public class ParsingBenchmark {

    private Document document;
    private String baseUrl;

    @Setup(Level.Trial)
    public void setup() {
        // Генерируем тестовый HTML с 2000 ссылками (имитация реальной страницы)
        StringBuilder sb = new StringBuilder("<html><body>");
        for (int i = 0; i < 2000; i++) {
            sb.append("<a href='http://site.ru/page").append(i).append("'>Link ").append(i).append("</a>");
            sb.append("<p>info@example").append(i).append(".com</p>");
        }
        sb.append("</body></html>");
        document = Jsoup.parse(sb.toString());
        baseUrl = "http://site.ru";
    }

    // Бенчмарк 1: классический for-цикл (как в ParsingService сейчас)
    @Benchmark
    public void parseWithForLoop(Blackhole bh) {
        Set<String> links = new HashSet<>();
        for (Element link : document.select("a[href]")) {
            String absUrl = link.absUrl("href");
            if (absUrl.startsWith(baseUrl) && !absUrl.equals(baseUrl)) {
                links.add(absUrl);
            }
        }
        bh.consume(links);
    }

    // Бенчмарк 2: Stream API (последовательный)
    @Benchmark
    public void parseWithStream(Blackhole bh) {
        Set<String> links = document.select("a[href]").stream()
                .map(l -> l.absUrl("href"))
                .filter(u -> u.startsWith(baseUrl) && !u.equals(baseUrl))
                .collect(Collectors.toSet());
        bh.consume(links);
    }

    // Бенчмарк 3: parallelStream (параллельный)
    @Benchmark
    public void parseWithParallelStream(Blackhole bh) {
        Set<String> links = document.select("a[href]").parallelStream()
                .map(l -> l.absUrl("href"))
                .filter(u -> u.startsWith(baseUrl) && !u.equals(baseUrl))
                .collect(Collectors.toSet());
        bh.consume(links);
    }

    // Точка входа для запуска бенчмарка
    public static void main(String[] args) throws Exception {
        Options opt = new OptionsBuilder()
                .include(ParsingBenchmark.class.getSimpleName())
                .build();
        new Runner(opt).run();
    }
}