package com.vayukavach.controller;

import com.vayukavach.dto.HouseholdDtos.ActionCompletionResponse;
import com.vayukavach.dto.HouseholdDtos.ActionDto;
import com.vayukavach.dto.HouseholdDtos.ActionStatusRequest;
import com.vayukavach.dto.HouseholdDtos.FilterEquipmentDto;
import com.vayukavach.dto.HouseholdDtos.FilterLogRequest;
import com.vayukavach.dto.HouseholdDtos.WellnessCheckinRequest;
import com.vayukavach.dto.TelemetryDtos.HazardPinRequest;
import com.vayukavach.security.RateLimitService;
import com.vayukavach.service.HouseholdActionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class ActionController {

    private final HouseholdActionService actionService;
    private final RateLimitService rateLimitService;

    public ActionController(HouseholdActionService actionService, RateLimitService rateLimitService) {
        this.actionService = actionService;
        this.rateLimitService = rateLimitService;
    }

    @PatchMapping("/actions/{id}/status")
    public ActionCompletionResponse updateActionStatus(
            @PathVariable Long id,
            @Valid @RequestBody ActionStatusRequest req) {
        return actionService.updateActionStatus(id, req.status());
    }

    @PostMapping("/actions/refresh")
    public ResponseEntity<?> refreshActions(
            @RequestParam(required = false) String city,
            @RequestParam(required = false, defaultValue = "ALL") String persona,
            HttpServletRequest httpReq) {
        if (!rateLimitService.tryConsume(httpReq.getRemoteAddr() + ":genai")) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "GenAI rate limit reached. Try again in 1 minute."));
        }
        List<ActionDto> list = actionService.refreshAiActions(city, persona);
        return ResponseEntity.ok(list);
    }

    @PostMapping("/wellness/checkin")
    public ResponseEntity<?> recordCheckin(
            @Valid @RequestBody WellnessCheckinRequest req,
            HttpServletRequest httpReq) {
        if (!rateLimitService.tryConsume(httpReq.getRemoteAddr() + ":wellness")) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Too many check-in requests. Please wait a minute."));
        }
        return ResponseEntity.ok(actionService.recordCheckin(req));
    }

    @PostMapping("/filters/log")
    public FilterEquipmentDto updateFilter(@Valid @RequestBody FilterLogRequest req) {
        return actionService.updateFilterLog(req);
    }

    @PostMapping("/hazards")
    public ResponseEntity<?> createHazardPin(
            @Valid @RequestBody HazardPinRequest req,
            HttpServletRequest httpReq) {
        if (!rateLimitService.tryConsume(httpReq.getRemoteAddr() + ":hazard")) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Hazard pin rate limit reached. Please wait before pinning again."));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(actionService.createCommunityHazardPin(req));
    }
}
