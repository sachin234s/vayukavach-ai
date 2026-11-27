package com.vayukavach.controller;

import com.vayukavach.domain.Household;
import com.vayukavach.dto.TelemetryDtos.TelemetryEvaluateRequest;
import com.vayukavach.dto.TelemetryDtos.TelemetryEvaluateResponse;
import com.vayukavach.security.RateLimitService;
import com.vayukavach.service.HouseholdContextService;
import com.vayukavach.service.SseAlertService;
import com.vayukavach.service.TelemetryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class TelemetryController {

    private final TelemetryService telemetryService;
    private final HouseholdContextService contextService;
    private final SseAlertService sseAlertService;
    private final RateLimitService rateLimitService;

    public TelemetryController(
            TelemetryService telemetryService,
            HouseholdContextService contextService,
            SseAlertService sseAlertService,
            RateLimitService rateLimitService) {
        this.telemetryService = telemetryService;
        this.contextService = contextService;
        this.sseAlertService = sseAlertService;
        this.rateLimitService = rateLimitService;
    }

    @PostMapping("/telemetry/evaluate")
    public ResponseEntity<?> evaluate(
            @Valid @RequestBody TelemetryEvaluateRequest request,
            HttpServletRequest httpReq) {
        if (!rateLimitService.tryConsume(httpReq.getRemoteAddr())) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Rate limit exceeded on telemetry/GenAI evaluation. Please wait a moment."));
        }
        Household household = contextService.resolveCurrentHousehold();
        TelemetryEvaluateResponse response = telemetryService.evaluate(household, request);
        return ResponseEntity.ok(response);
    }

    @GetMapping(value = "/stream/alerts", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamAlerts() {
        Household household = contextService.resolveCurrentHousehold();
        return sseAlertService.subscribe(household.getId());
    }
}
