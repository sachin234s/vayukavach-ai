package com.vayukavach.controller;

import com.vayukavach.domain.Household;
import com.vayukavach.dto.AuthDtos.PrivacySettingsRequest;
import com.vayukavach.security.PromptSanitizer;
import com.vayukavach.service.HouseholdContextService;
import com.vayukavach.service.PrivacyVaultService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/privacy")
public class PrivacyController {

    private final PrivacyVaultService privacyVaultService;
    private final HouseholdContextService contextService;
    private final PromptSanitizer promptSanitizer;

    public PrivacyController(
            PrivacyVaultService privacyVaultService,
            HouseholdContextService contextService,
            PromptSanitizer promptSanitizer) {
        this.privacyVaultService = privacyVaultService;
        this.contextService = contextService;
        this.promptSanitizer = promptSanitizer;
    }

    @PatchMapping("/settings")
    public Map<String, Object> updateSettings(@RequestBody PrivacySettingsRequest req) {
        privacyVaultService.updatePrivacySettings(req.locationTrackingEnabled());
        return Map.of(
                "status", "UPDATED",
                "locationTrackingEnabled", req.locationTrackingEnabled()
        );
    }

    @GetMapping("/prompt-preview")
    public Map<String, Object> promptPreview() {
        Household h = contextService.resolveCurrentHousehold();
        return promptSanitizer.getLatestSanitizedPayload(h.getId());
    }

    @GetMapping("/export")
    public ResponseEntity<Map<String, Object>> exportData() {
        Map<String, Object> payload = privacyVaultService.exportHouseholdData();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=vayukavach-dpdp-export.json")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload);
    }

    @DeleteMapping("/forget")
    public Map<String, Object> forgetFamilyData() {
        privacyVaultService.forgetHouseholdData();
        return Map.of(
                "status", "FORGOTTEN",
                "message", "All household profiles, health conditions, wellness check-ins, and telemetry logs have been permanently deleted under the DPDP Act."
        );
    }

    @PostMapping("/restore-demo")
    public Map<String, Object> restoreDemo() {
        Household h = contextService.getOrCreateDemoHousehold();
        return Map.of(
                "status", "RESTORED",
                "familyName", h.getFamilyName()
        );
    }
}
