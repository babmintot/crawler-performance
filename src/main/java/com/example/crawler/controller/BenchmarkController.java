package com.example.crawler.controller;

import com.example.crawler.benchmark.DbBenchmarkService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/benchmark")
public class BenchmarkController {

    @Autowired
    private DbBenchmarkService benchmarkService;

    @GetMapping("/run")
    public Map<String, Object> runBenchmark() {
        return benchmarkService.runFullBenchmark();
    }

    @PostMapping("/insert/single")
    public Map<String, Object> singleInsert() {
        return benchmarkService.benchmarkSingleInsert();
    }

    @PostMapping("/insert/batch")
    public Map<String, Object> batchInsert(@RequestParam(defaultValue = "100") int count) {
        return benchmarkService.benchmarkBatchInsert(count);
    }

    @GetMapping("/read/key")
    public Map<String, Object> readByKey() {
        return benchmarkService.benchmarkReadByKey();
    }

    @GetMapping("/read/filter")
    public Map<String, Object> readWithFilter() {
        return benchmarkService.benchmarkReadWithFilter();
    }
}