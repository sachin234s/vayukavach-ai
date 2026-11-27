package com.vayukavach.controller;

import com.vayukavach.dto.HouseholdDtos.CreateMemberRequest;
import com.vayukavach.dto.HouseholdDtos.FamilyMemberDto;
import com.vayukavach.dto.HouseholdDtos.MemberUiPreferencesDto;
import com.vayukavach.service.FamilyMemberService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/members")
public class FamilyMemberController {

    private final FamilyMemberService familyMemberService;

    public FamilyMemberController(FamilyMemberService familyMemberService) {
        this.familyMemberService = familyMemberService;
    }

    @GetMapping
    public List<FamilyMemberDto> listMembers() {
        return familyMemberService.getFamilyMembers();
    }

    @PostMapping
    public ResponseEntity<FamilyMemberDto> addMember(@Valid @RequestBody CreateMemberRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(familyMemberService.createFamilyMember(req));
    }

    @PatchMapping("/{id}/preferences")
    public FamilyMemberDto updatePreferences(
            @PathVariable Long id,
            @RequestBody MemberUiPreferencesDto preferences) {
        return familyMemberService.updateMemberPreferences(id, preferences);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> removeMember(@PathVariable Long id) {
        familyMemberService.deleteFamilyMember(id);
        return Map.of("status", "DELETED", "memberId", id);
    }
}
