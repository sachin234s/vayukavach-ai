package com.vayukavach.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Server-Sent Events (SSE) broadcaster for real-time smog interception and inversion spike alerts.
 */
@Service
public class SseAlertService {

    private final Map<Long, List<SseEmitter>> emittersByHousehold = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long householdId) {
        SseEmitter emitter = new SseEmitter(0L); // keep open until client disconnects or container resets
        emittersByHousehold.computeIfAbsent(householdId, k -> new CopyOnWriteArrayList<>()).add(emitter);

        emitter.onCompletion(() -> removeEmitter(householdId, emitter));
        emitter.onTimeout(() -> removeEmitter(householdId, emitter));
        emitter.onError(e -> removeEmitter(householdId, emitter));

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data(Map.of(
                            "status", "SUBSCRIBED",
                            "timestamp", Instant.now().toString()
                    )));
        } catch (IOException e) {
            removeEmitter(householdId, emitter);
        }

        return emitter;
    }

    public void pushAlert(Long householdId, String eventType, Map<String, Object> payload) {
        List<SseEmitter> list = emittersByHousehold.get(householdId);
        if (list == null || list.isEmpty()) {
            return;
        }
        for (SseEmitter emitter : list) {
            try {
                emitter.send(SseEmitter.event()
                        .name(eventType)
                        .data(payload));
            } catch (Exception e) {
                removeEmitter(householdId, emitter);
            }
        }
    }

    @Scheduled(fixedRate = 25000)
    public void sendHeartbeats() {
        emittersByHousehold.forEach((householdId, list) -> {
            for (SseEmitter emitter : list) {
                try {
                    emitter.send(SseEmitter.event()
                            .name("heartbeat")
                            .data(Map.of("ts", Instant.now().toEpochMilli())));
                } catch (Exception e) {
                    removeEmitter(householdId, emitter);
                }
            }
        });
    }

    private void removeEmitter(Long householdId, SseEmitter emitter) {
        List<SseEmitter> list = emittersByHousehold.get(householdId);
        if (list != null) {
            list.remove(emitter);
        }
    }
}
