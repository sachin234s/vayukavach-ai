package com.vayukavach.controller;

import com.vayukavach.service.GeminiGenAiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private final GeminiGenAiService geminiService;

    public HealthController(GeminiGenAiService geminiService) {
        this.geminiService = geminiService;
    }

    @GetMapping
    public Map<String, Object> health() {
        Runtime rt = Runtime.getRuntime();
        long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
        long maxMb = rt.maxMemory() / (1024 * 1024);
        return Map.of(
                "status", "UP",
                "service", "VayuKavach AI",
                "aiEngineMode", geminiService.isLiveGeminiEnabled() ? "GEMINI_LIVE" : "SMART_RULE_SIMULATOR",
                "timestamp", Instant.now().toString(),
                "jvmMemoryUsedMb", usedMb,
                "jvmMemoryMaxMb", maxMb
        );
    }
}
