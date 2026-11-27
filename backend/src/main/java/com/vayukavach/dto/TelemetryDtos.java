package com.vayukavach.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/**
 * Moving telemetry interception, route corridor, and community hazard pin DTOs.
 */
public final class TelemetryDtos {

    private TelemetryDtos() {}

    public record TelemetryEvaluateRequest(
            @Size(max = 32) String cityKey,
            @DecimalMin("-90.0") @DecimalMax("90.0") double lat,
            @DecimalMin("-180.0") @DecimalMax("180.0") double lon,
            boolean isMoving,
            @Min(0) @Max(300) double speedKmh,
            @Min(0) @Max(360) double headingDeg,
            boolean simulateInversionSpike,
            @Size(max = 32) String focusPersona
    ) {}

    public record RouteSegmentDto(
            String label,
            String type,
            int estimatedAqi,
            List<List<Double>> coordinates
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

    public record HazardPinRequest(
            @NotBlank @Size(max = 32) String cityKey,
            @DecimalMin("-90.0") @DecimalMax("90.0") double lat,
            @DecimalMin("-180.0") @DecimalMax("180.0") double lon,
            @NotBlank @Size(max = 100) String triggerType,
            @Size(max = 80) String label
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
            List<HouseholdDtos.ActionDto> updatedActions
    ) {}
}
