package com.vayukavach.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    @GetMapping
    public Map<String, Object> health() {
        Runtime rt = Runtime.getRuntime();
        long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
        long maxMb = rt.maxMemory() / (1024 * 1024);
        return Map.of(
                "status", "UP",
                "service", "VayuKavach AI",
                "timestamp", Instant.now().toString(),
                "jvmMemoryUsedMb", usedMb,
                "jvmMemoryMaxMb", maxMb
        );
    }
}
