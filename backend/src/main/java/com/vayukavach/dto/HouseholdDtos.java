package com.vayukavach.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/**
 * Family member profile, UI preferences, smart action, wellness check-in, and filter equipment DTOs.
 */
public final class HouseholdDtos {

    private HouseholdDtos() {}

    public record MemberUiPreferencesDto(
            boolean seniorMode,
            String lang,
            String activeTab,
            int commuteKm,
            boolean compactMap,
            String preferredCity
    ) {}

    public record FamilyMemberDto(
            Long id,
            String personaType,
            String anonymizedCode,
            String displayName,
            int age,
            String healthConditions,
            double sensitivityMultiplier,
            MemberUiPreferencesDto uiPreferences
    ) {}

    public record CreateMemberRequest(
            @NotBlank @Size(max = 60) String displayName,
            @Min(1) @Max(115) int age,
            @NotBlank @Size(max = 16) String personaType,
            @Size(max = 200) String healthConditions,
            MemberUiPreferencesDto uiPreferences
    ) {}

    public record ActionDto(
            Long id,
            String personaType,
            String titleEn,
            String titleHi,
            String descriptionEn,
            String descriptionHi,
            String category,
            int priority,
            String status,
            double estimatedPm25SavedUg,
            double estimatedCo2SavedG,
            String grapStage,
            String triggerReason
    ) {}

    public record ActionStatusRequest(
            @NotBlank String status
    ) {}

    public record ActionCompletionResponse(
            ActionDto action,
            double pm25SavedTotalUg,
            double co2SavedTotalG,
            double pm25InhaledEstimateUg,
            String aiAdaptationNoteEn,
            String aiAdaptationNoteHi,
            List<ActionDto> prioritizedActions
    ) {}

    public record WellnessCheckinRequest(
            Long memberId,
            @NotBlank @Size(max = 32) String mood,
            @Size(max = 250) String notes,
            @Min(0) @Max(500) int aqiAtCheckin
    ) {}

    public record WellnessCheckinDto(
            Long id,
            Long memberId,
            String mood,
            String notes,
            int aqiAtCheckin,
            Instant createdAt
    ) {}

    public record FilterEquipmentDto(
            Long id,
            String equipmentType,
            String label,
            int totalCapacityHours,
            double usedHours,
            double remainingPercent
    ) {}

    public record FilterLogRequest(
            Long equipmentId,
            double addHours,
            boolean resetReplaced
    ) {}
}
