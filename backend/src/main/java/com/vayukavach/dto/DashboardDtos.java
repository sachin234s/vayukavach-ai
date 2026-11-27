package com.vayukavach.dto;

import java.util.List;
import java.util.Map;

/**
 * CPCB AQI status, weather, forecast, history/outlook, city preset, and aggregate dashboard DTOs.
 */
public final class DashboardDtos {

    private DashboardDtos() {}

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
            String trafficLight,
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
            String iconKey,
            String inversionRisk,
            double visibilityKm,
            String sunriseIst,
            String sunsetIst,
            String source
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
            String aiEngineMode,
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
            List<HouseholdDtos.FamilyMemberDto> members,
            List<TelemetryDtos.HotspotDto> hotspots,
            List<TelemetryDtos.RouteSegmentDto> routes,
            List<HouseholdDtos.ActionDto> actions,
            List<HouseholdDtos.WellnessCheckinDto> recentCheckins,
            List<HouseholdDtos.FilterEquipmentDto> filters,
            List<CityPresetDto> cities,
            Map<String, Object> sanitizedPromptPreview
    ) {}
}
