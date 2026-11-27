package com.vayukavach.controller;

import com.vayukavach.dto.ApiDtos.*;
import com.vayukavach.security.RateLimitService;
import com.vayukavach.service.DashboardService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class ActionController {

    private final DashboardService dashboardService;
    private final RateLimitService rateLimitService;

    public ActionController(DashboardService dashboardService, RateLimitService rateLimitService) {
        this.dashboardService = dashboardService;
        this.rateLimitService = rateLimitService;
    }

    @PatchMapping("/actions/{id}/status")
    public ActionCompletionResponse updateActionStatus(
            @PathVariable Long id,
            @Valid @RequestBody ActionStatusRequest req) {
        return dashboardService.updateActionStatus(id, req.status());
    }

    @PostMapping("/actions/refresh")
    public ResponseEntity<?> refreshActions(
            @RequestParam(required = false) String city,
            @RequestParam(required = false, defaultValue = "ALL") String persona,
            HttpServletRequest httpReq) {
        if (!rateLimitService.tryConsume(httpReq.getRemoteAddr())) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "GenAI rate limit reached. Try again in 1 minute."));
        }
        List<ActionDto> list = dashboardService.refreshAiActions(city, persona);
        return ResponseEntity.ok(list);
    }

    @PostMapping("/wellness/checkin")
    public WellnessCheckinDto recordCheckin(@Valid @RequestBody WellnessCheckinRequest req) {
        return dashboardService.recordCheckin(req);
    }

    @PostMapping("/filters/log")
    public FilterEquipmentDto updateFilter(@RequestBody FilterLogRequest req) {
        return dashboardService.updateFilterLog(req);
    }

    @PostMapping("/hazards")
    public HotspotDto createHazardPin(@Valid @RequestBody HazardPinRequest req) {
        return dashboardService.createCommunityHazardPin(req);
    }
}
