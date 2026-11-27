package com.vayukavach.service;

import com.vayukavach.domain.ActionRecommendation;
import com.vayukavach.domain.AqiHotspot;
import com.vayukavach.domain.FamilyMember;
import com.vayukavach.domain.FilterEquipment;
import com.vayukavach.domain.Household;
import com.vayukavach.domain.WellnessCheckin;
import com.vayukavach.dto.DashboardDtos.CityPresetDto;
import com.vayukavach.dto.DashboardDtos.CpcbStatusDto;
import com.vayukavach.dto.DashboardDtos.DailyHistoryPointDto;
import com.vayukavach.dto.DashboardDtos.DashboardResponse;
import com.vayukavach.dto.DashboardDtos.FutureOutlookDto;
import com.vayukavach.dto.DashboardDtos.PollutantsDto;
import com.vayukavach.dto.DashboardDtos.WeatherDto;
import com.vayukavach.dto.HouseholdDtos.ActionDto;
import com.vayukavach.repository.ActionRecommendationRepository;
import com.vayukavach.repository.AqiHotspotRepository;
import com.vayukavach.repository.FamilyMemberRepository;
import com.vayukavach.repository.FilterEquipmentRepository;
import com.vayukavach.repository.HouseholdRepository;
import com.vayukavach.repository.WellnessCheckinRepository;
import com.vayukavach.security.PromptSanitizer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Orchestrates the read/aggregate dashboard payload combining CPCB status, weather,
 * sanitized GenAI prompt preview, routes, 7-day history, and 3-day outlook.
 */
@Service
public class DashboardService {

    private static final double DEFAULT_DELHI_LAT = 28.6469;
    private static final double DEFAULT_DELHI_LON = 77.3164;

    private final HouseholdContextService contextService;
    private final HouseholdRepository householdRepository;
    private final FamilyMemberRepository memberRepository;
    private final FamilyMemberService familyMemberService;
    private final AqiHotspotRepository hotspotRepository;
    private final ActionRecommendationRepository actionRepository;
    private final WellnessCheckinRepository checkinRepository;
    private final FilterEquipmentRepository filterRepository;
    private final CpcbAqiCalculator cpcbCalculator;
    private final TelemetryService telemetryService;
    private final GeminiGenAiService geminiService;
    private final GeoHashUtil geoHashUtil;
    private final PromptSanitizer promptSanitizer;
    private final LocationWeatherService locationWeatherService;
    private final OutlookProjectionService outlookProjectionService;
    private final DtoMapper dtoMapper;

    public DashboardService(
            HouseholdContextService contextService,
            HouseholdRepository householdRepository,
            FamilyMemberRepository memberRepository,
            FamilyMemberService familyMemberService,
            AqiHotspotRepository hotspotRepository,
            ActionRecommendationRepository actionRepository,
            WellnessCheckinRepository checkinRepository,
            FilterEquipmentRepository filterRepository,
            CpcbAqiCalculator cpcbCalculator,
            TelemetryService telemetryService,
            GeminiGenAiService geminiService,
            GeoHashUtil geoHashUtil,
            PromptSanitizer promptSanitizer,
            LocationWeatherService locationWeatherService,
            OutlookProjectionService outlookProjectionService,
            DtoMapper dtoMapper) {
        this.contextService = contextService;
        this.householdRepository = householdRepository;
        this.memberRepository = memberRepository;
        this.familyMemberService = familyMemberService;
        this.hotspotRepository = hotspotRepository;
        this.actionRepository = actionRepository;
        this.checkinRepository = checkinRepository;
        this.filterRepository = filterRepository;
        this.cpcbCalculator = cpcbCalculator;
        this.telemetryService = telemetryService;
        this.geminiService = geminiService;
        this.geoHashUtil = geoHashUtil;
        this.promptSanitizer = promptSanitizer;
        this.locationWeatherService = locationWeatherService;
        this.outlookProjectionService = outlookProjectionService;
        this.dtoMapper = dtoMapper;
    }

    /**
     * Builds the unified dashboard payload for a household, city/GPS location, and optional inversion spike.
     */
    @Transactional
    public DashboardResponse getDashboard(
            String requestedCity,
            String personaFilter,
            boolean inversionSpike,
            Double lat,
            Double lon,
            String locationLabel) {

        Household household = contextService.resolveCurrentHousehold();
        boolean hasCoords = lat != null && lon != null && (Math.abs(lat) > 0.001 || Math.abs(lon) > 0.001);
        String cityKey = resolveCityKey(household, requestedCity, hasCoords, lat, lon);

        Instant now = Instant.now();
        hotspotRepository.deleteExpiredHazardPins(now);
        List<AqiHotspot> hotspots = hotspotRepository.findActiveByCityKey(cityKey, now);
        AqiHotspot primary = hotspots.isEmpty() ? null : hotspots.get(0);

        double activeLat = hasCoords ? lat : (primary != null ? primary.getLat() : DEFAULT_DELHI_LAT);
        double activeLon = hasCoords ? lon : (primary != null ? primary.getLon() : DEFAULT_DELHI_LON);
        GeoHashUtil.SnappedGrid snapped = geoHashUtil.snapTo300mGrid(cityKey, activeLat, activeLon);

        int baseAqi = computeEffectiveAqi(primary, hasCoords, activeLat, activeLon, inversionSpike);
        CpcbStatusDto status = cpcbCalculator.evaluateStatus(baseAqi, personaFilter, inversionSpike);
        PollutantsDto pollutants = buildPollutants(primary, status.aqi());
        WeatherDto weather = locationWeatherService.getCurrentWeather(
                cityKey, snapped.fuzzedLat(), snapped.fuzzedLon(), status.aqi());

        List<FamilyMember> members = memberRepository.findByHouseholdIdOrderByIdAsc(household.getId());
        List<ActionDto> filteredActions = filterTopActions(household.getId(), personaFilter);
        List<WellnessCheckin> checkins = checkinRepository.findTop10ByHouseholdIdOrderByCreatedAtDesc(household.getId());
        List<FilterEquipment> filters = filterRepository.findByHouseholdIdOrderByIdAsc(household.getId());

        String latestMood = checkins.isEmpty() ? "FRESH" : checkins.get(0).getMood();
        String trigger = primary != null ? primary.getDominantTrigger() : "Urban Smog";
        Map<String, Object> promptPreview = promptSanitizer.buildSanitizedPayload(
                household.getId(), cityKey, snapped.gridId(),
                status.aqi(), status.grapStage(), trigger, false, members, latestMood, personaFilter
        );

        double baselineInhaled = Math.max(12.0,
                dtoMapper.round1(pollutants.pm25() * 1.45 - household.getPm25SavedTotalUg() * 0.25));
        String resolvedLabel = resolveLocationLabel(locationLabel, hasCoords, snapped.gridId(), cityKey);

        List<DailyHistoryPointDto> history7d = outlookProjectionService.build7DayHistory(
                status.aqi(), weather, household.getPm25SavedTotalUg(), checkins);
        List<FutureOutlookDto> futureOutlook3d = outlookProjectionService.build3DayFutureOutlook(
                status.aqi(), weather, members);

        return new DashboardResponse(
                contextService.isDemoSession(),
                geminiService.isLiveGeminiEnabled() ? "GEMINI_LIVE" : "SMART_RULE_SIMULATOR",
                household.getHouseholdCode(),
                household.getFamilyName(),
                cityKey,
                CityCatalog.displayName(cityKey),
                resolvedLabel,
                hasCoords,
                snapped.fuzzedLat(),
                snapped.fuzzedLon(),
                snapped.gridId(),
                household.isLocationTrackingEnabled(),
                dtoMapper.round1(household.getPm25SavedTotalUg()),
                dtoMapper.round1(household.getCo2SavedTotalG()),
                baselineInhaled,
                weather,
                status,
                pollutants,
                cpcbCalculator.build12HourForecast(baseAqi, inversionSpike),
                history7d,
                futureOutlook3d,
                members.stream().map(familyMemberService::toMemberDto).toList(),
                hotspots.stream().map(telemetryService::toHotspotDto).toList(),
                telemetryService.buildRouteSegments(hotspots),
                filteredActions,
                checkins.stream().map(dtoMapper::toCheckinDto).toList(),
                filters.stream().map(dtoMapper::toFilterDto).toList(),
                getCityPresets(),
                promptPreview
        );
    }

    /**
     * Returns curated Indian cities with live peak active hotspot AQI readings.
     */
    @Transactional(readOnly = true)
    public List<CityPresetDto> getCityPresets() {
        Instant now = Instant.now();
        return CityCatalog.PRESETS.stream()
                .map(seed -> {
                    List<AqiHotspot> list = hotspotRepository.findActiveByCityKey(seed.key(), now);
                    int aqi = list.isEmpty() ? seed.fallbackAqi() : list.get(0).getAqi();
                    return new CityPresetDto(seed.key(), seed.name(), seed.zoneLabel(), seed.lat(), seed.lon(), aqi);
                })
                .toList();
    }

    private String resolveCityKey(
            Household household, String requestedCity, boolean hasCoords, Double lat, Double lon) {
        String cityKey;
        if (requestedCity != null && !requestedCity.isBlank()) {
            cityKey = requestedCity.toUpperCase();
        } else if (hasCoords) {
            cityKey = locationWeatherService.inferNearestCityKey(lat, lon);
        } else {
            cityKey = household.getCityKey();
        }
        if (!cityKey.equals(household.getCityKey())) {
            household.setCityKey(cityKey);
            householdRepository.save(household);
        }
        return cityKey;
    }

    private int computeEffectiveAqi(
            AqiHotspot primary, boolean hasCoords, double activeLat, double activeLon, boolean inversionSpike) {
        int baseAqi = primary != null ? primary.getAqi() : 210;
        if (hasCoords && primary != null) {
            double distKm = geoHashUtil.haversineKm(activeLat, activeLon, primary.getLat(), primary.getLon());
            if (distKm > 40.0) {
                baseAqi = Math.max(68, (int) Math.round(baseAqi * 0.72));
            }
        }
        return inversionSpike ? Math.min(488, Math.max(baseAqi + 95, 415)) : baseAqi;
    }

    private PollutantsDto buildPollutants(AqiHotspot primary, int aqi) {
        double matchedPm25 = cpcbCalculator.estimatePm25ForAqi(aqi);
        double matchedPm10 = cpcbCalculator.estimatePm10ForAqi(aqi);
        return primary != null
                ? new PollutantsDto(matchedPm25, matchedPm10, primary.getNo2(), primary.getSo2(), primary.getCo(), primary.getO3())
                : new PollutantsDto(matchedPm25, matchedPm10, 45, 14, 1.5, 42);
    }

    private List<ActionDto> filterTopActions(Long householdId, String personaFilter) {
        List<ActionRecommendation> allActions =
                actionRepository.findByHouseholdIdOrderByPriorityAscCreatedAtDesc(householdId);
        List<ActionDto> filtered = allActions.stream()
                .filter(a -> personaFilter == null || personaFilter.isBlank() || "ALL".equalsIgnoreCase(personaFilter)
                        || a.getPersonaType().equalsIgnoreCase(personaFilter))
                .limit(3)
                .map(telemetryService::toActionDto)
                .toList();
        if (filtered.isEmpty() && !allActions.isEmpty()) {
            return allActions.stream().limit(3).map(telemetryService::toActionDto).toList();
        }
        return filtered;
    }

    private String resolveLocationLabel(
            String locationLabel, boolean hasCoords, String gridId, String cityKey) {
        if (locationLabel != null && !locationLabel.isBlank()) {
            return locationLabel;
        }
        return hasCoords
                ? "Current GPS (~300m Grid " + gridId + ")"
                : CityCatalog.displayName(cityKey);
    }
}
