package com.vayukavach.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public class ApiDtos {

    public record AuthRequest(
            @Email @NotBlank String email,
            @NotBlank @Size(min = 6) String password,
            String displayName,
            String familyName,
            String cityKey
    ) {}

    public record AuthResponse(
            String token,
            String email,
            String displayName,
            Long householdId,
            String familyName,
            String cityKey
    ) {}

    public record TelemetryEvaluateRequest(
            @Size(max = 32) String cityKey,
            @jakarta.validation.constraints.DecimalMin("-90.0") @jakarta.validation.constraints.DecimalMax("90.0") double lat,
            @jakarta.validation.constraints.DecimalMin("-180.0") @jakarta.validation.constraints.DecimalMax("180.0") double lon,
            boolean isMoving,
            @Min(0) @Max(300) double speedKmh,
            @Min(0) @Max(360) double headingDeg,
            boolean simulateInversionSpike,
            @Size(max = 32) String focusPersona
    ) {}

    public record RouteSegmentDto(
            String label,
            String type, // POLLUTED, SAFE
            int estimatedAqi,
            List<List<Double>> coordinates
    ) {}

    public record TelemetryEvaluateResponse(
            String gridId,
            double fuzzedLat,
            double fuzzedLon,
            int aqi,
            String category,
            String grapStage,
            boolean interceptionTriggered,
            boolean predictiveSpikeTriggered,
            String alertTitleEn,
            String alertTitleHi,
            String alertMessageEn,
            String alertMessageHi,
            List<HotspotDto> nearbyHotspots,
            List<RouteSegmentDto> suggestedRoutes,
            List<ActionDto> updatedActions
    ) {}

    public record CpcbStatusDto(
            int aqi,
            String category,
            String categoryHi,
            String colorHex,
            String textColorHex,
            String safetyVerdictEn,
            String safetyVerdictHi,
            String safeOutdoorWindowEn,
            String safeOutdoorWindowHi,
            String trafficLight, // GO, WAIT, AVOID
            String grapStage,
            String grapAdvisoryEn,
            String grapAdvisoryHi
    ) {}

    public record PollutantsDto(
            double pm25,
            double pm10,
            double no2,
            double so2,
            double co,
            double o3
    ) {}

    public record WeatherDto(
            double temperatureC,
            double feelsLikeC,
            int humidityPercent,
            double windSpeedKmh,
            String windDirection,
            String conditionEn,
            String conditionHi,
            String iconKey, // haze, sun, cloud, wind, fog
            String inversionRisk, // HIGH, MODERATE, LOW
            double visibilityKm,
            String sunriseIst,
            String sunsetIst,
            String source // OPEN_METEO_LIVE or INDIAN_SEASONAL_SIMULATOR
    ) {}

    public record LocationSearchResultDto(
            String label,
            String subLabel,
            String cityKey,
            double lat,
            double lon,
            Integer estimatedAqi
    ) {}

    public record HourlyForecastDto(
            String hourLabel,
            int hour24,
            int predictedAqi,
            String category,
            String colorHex,
            String trafficLight,
            String triggerNote
    ) {}

    public record DailyHistoryPointDto(
            String dateLabel,
            String dayName,
            int avgAqi,
            int peakAqi,
            String category,
            String colorHex,
            double pm25Avg,
            double tempAvgC,
            int humidityAvg,
            double pm25SavedUg,
            String dominantTrigger,
            String wellnessMood
    ) {}

    public record FutureOutlookDto(
            String dayLabel,
            String dateLabel,
            int projectedAqi,
            String category,
            String categoryHi,
            String colorHex,
            String trafficLight,
            String weatherSummaryEn,
            String weatherSummaryHi,
            String recommendationEn,
            String recommendationHi,
            String triggerReason,
            int confidencePercent
    ) {}

    public record HotspotDto(
            Long id,
            String cityKey,
            String stationName,
            String gridId,
            double lat,
            double lon,
            int aqi,
            double pm25,
            double pm10,
            String dominantTrigger,
            boolean isHazardPin,
            Instant expiresAt
    ) {}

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
            @NotBlank @Size(max = 32) String mood, // FRESH, MILD_IRRITATION, BREATHLESS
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

    public record HazardPinRequest(
            @NotBlank @Size(max = 32) String cityKey,
            @jakarta.validation.constraints.DecimalMin("-90.0") @jakarta.validation.constraints.DecimalMax("90.0") double lat,
            @jakarta.validation.constraints.DecimalMin("-180.0") @jakarta.validation.constraints.DecimalMax("180.0") double lon,
            @NotBlank @Size(max = 100) String triggerType,
            @Size(max = 80) String label
    ) {}

    public record PrivacySettingsRequest(
            boolean locationTrackingEnabled
    ) {}

    public record CityPresetDto(
            String key,
            String name,
            String zoneLabel,
            double lat,
            double lon,
            int currentAqi
    ) {}

    public record DashboardResponse(
            boolean isDemoMode,
            String aiEngineMode, // GEMINI_LIVE or SMART_RULE_SIMULATOR
            String householdCode,
            String familyName,
            String cityKey,
            String cityName,
            String resolvedLocationLabel,
            boolean usingLiveGps,
            double activeLat,
            double activeLon,
            String homeGridId,
            boolean locationTrackingEnabled,
            double pm25SavedTotalUg,
            double co2SavedTotalG,
            double pm25InhaledBaselineUg,
            WeatherDto weather,
            CpcbStatusDto status,
            PollutantsDto pollutants,
            List<HourlyForecastDto> forecast12h,
            List<DailyHistoryPointDto> history7d,
            List<FutureOutlookDto> futureOutlook3d,
            List<FamilyMemberDto> members,
            List<HotspotDto> hotspots,
            List<RouteSegmentDto> routes,
            List<ActionDto> actions,
            List<WellnessCheckinDto> recentCheckins,
            List<FilterEquipmentDto> filters,
            List<CityPresetDto> cities,
            Map<String, Object> sanitizedPromptPreview
    ) {}
}
