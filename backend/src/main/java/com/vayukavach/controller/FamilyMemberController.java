package com.vayukavach.controller;

import com.vayukavach.dto.ApiDtos.CreateMemberRequest;
import com.vayukavach.dto.ApiDtos.FamilyMemberDto;
import com.vayukavach.dto.ApiDtos.MemberUiPreferencesDto;
import com.vayukavach.service.DashboardService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/members")
public class FamilyMemberController {

    private final DashboardService dashboardService;

    public FamilyMemberController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public List<FamilyMemberDto> listMembers() {
        return dashboardService.getFamilyMembers();
    }

    @PostMapping
    public ResponseEntity<FamilyMemberDto> addMember(@Valid @RequestBody CreateMemberRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(dashboardService.createFamilyMember(req));
    }

    @PatchMapping("/{id}/preferences")
    public FamilyMemberDto updatePreferences(
            @PathVariable Long id,
            @RequestBody MemberUiPreferencesDto preferences) {
        return dashboardService.updateMemberPreferences(id, preferences);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> removeMember(@PathVariable Long id) {
        dashboardService.deleteFamilyMember(id);
        return Map.of("status", "DELETED", "memberId", id);
    }
}
