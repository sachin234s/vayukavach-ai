package com.vayukavach.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vayukavach.domain.*;
import com.vayukavach.dto.ApiDtos.*;
import com.vayukavach.repository.*;
import com.vayukavach.security.PromptSanitizer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final HouseholdContextService contextService;
    private final HouseholdRepository householdRepository;
    private final FamilyMemberRepository memberRepository;
    private final AqiHotspotRepository hotspotRepository;
    private final ActionRecommendationRepository actionRepository;
    private final WellnessCheckinRepository checkinRepository;
    private final FilterEquipmentRepository filterRepository;
    private final TelemetryLogRepository telemetryLogRepository;
    private final UserAccountRepository userAccountRepository;
    private final CpcbAqiCalculator cpcbCalculator;
    private final TelemetryService telemetryService;
    private final GeminiGenAiService geminiService;
    private final GeoHashUtil geoHashUtil;
    private final PromptSanitizer promptSanitizer;
    private final LocationWeatherService locationWeatherService;
    private final ObjectMapper objectMapper;

    public DashboardService(
            HouseholdContextService contextService,
            HouseholdRepository householdRepository,
            FamilyMemberRepository memberRepository,
            AqiHotspotRepository hotspotRepository,
            ActionRecommendationRepository actionRepository,
            WellnessCheckinRepository checkinRepository,
            FilterEquipmentRepository filterRepository,
            TelemetryLogRepository telemetryLogRepository,
            UserAccountRepository userAccountRepository,
            CpcbAqiCalculator cpcbCalculator,
            TelemetryService telemetryService,
            GeminiGenAiService geminiService,
            GeoHashUtil geoHashUtil,
            PromptSanitizer promptSanitizer,
            LocationWeatherService locationWeatherService,
            ObjectMapper objectMapper) {
        this.contextService = contextService;
        this.householdRepository = householdRepository;
        this.memberRepository = memberRepository;
        this.hotspotRepository = hotspotRepository;
        this.actionRepository = actionRepository;
        this.checkinRepository = checkinRepository;
        this.filterRepository = filterRepository;
        this.telemetryLogRepository = telemetryLogRepository;
        this.userAccountRepository = userAccountRepository;
        this.cpcbCalculator = cpcbCalculator;
        this.telemetryService = telemetryService;
        this.geminiService = geminiService;
        this.geoHashUtil = geoHashUtil;
        this.promptSanitizer = promptSanitizer;
        this.locationWeatherService = locationWeatherService;
        this.objectMapper = objectMapper;
    }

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

        // Purge expired 4-hour community hazard pins
        hotspotRepository.deleteExpiredHazardPins(Instant.now());

        List<AqiHotspot> hotspots = hotspotRepository.findActiveByCityKey(cityKey, Instant.now());
        AqiHotspot primary = hotspots.isEmpty() ? null : hotspots.get(0);

        double activeLat = hasCoords ? lat : (primary != null ? primary.getLat() : 28.6469);
        double activeLon = hasCoords ? lon : (primary != null ? primary.getLon() : 77.3164);

        GeoHashUtil.SnappedGrid snapped = geoHashUtil.snapTo300mGrid(cityKey, activeLat, activeLon);

        // If exact coordinates belong to a custom searched location or live GPS far from preset, adjust AQI smoothly
        int baseAqi = primary != null ? primary.getAqi() : 210;
        if (hasCoords && primary != null) {
            double distKm = geoHashUtil.haversineKm(activeLat, activeLon, primary.getLat(), primary.getLon());
            if (distKm > 40.0) {
                // Outside immediate hotspot center: attenuate urban hotspot intensity realistically
                baseAqi = Math.max(68, (int) Math.round(baseAqi * 0.72));
            }
        }
        if (inversionSpike) {
            baseAqi = Math.min(488, Math.max(baseAqi + 95, 415));
        }

        CpcbStatusDto status = cpcbCalculator.evaluateStatus(baseAqi, personaFilter, inversionSpike);
        double matchedPm25 = cpcbCalculator.estimatePm25ForAqi(status.aqi());
        double matchedPm10 = cpcbCalculator.estimatePm10ForAqi(status.aqi());
        PollutantsDto pollutants = primary != null
                ? new PollutantsDto(
                        matchedPm25,
                        matchedPm10,
                        primary.getNo2(), primary.getSo2(), primary.getCo(), primary.getO3())
                : new PollutantsDto(matchedPm25, matchedPm10, 45, 14, 1.5, 42);

        WeatherDto weather = locationWeatherService.getCurrentWeather(cityKey, snapped.fuzzedLat(), snapped.fuzzedLon(), status.aqi());

        List<FamilyMember> members = memberRepository.findByHouseholdIdOrderByIdAsc(household.getId());
        List<ActionRecommendation> allActions = actionRepository.findByHouseholdIdOrderByPriorityAscCreatedAtDesc(household.getId());

        List<ActionDto> filteredActions = allActions.stream()
                .filter(a -> personaFilter == null || personaFilter.isBlank() || "ALL".equalsIgnoreCase(personaFilter)
                        || a.getPersonaType().equalsIgnoreCase(personaFilter))
                .limit(3)
                .map(telemetryService::toActionDto)
                .toList();

        // Fallback if specific persona has no pending action yet
        if (filteredActions.isEmpty() && !allActions.isEmpty()) {
            filteredActions = allActions.stream().limit(3).map(telemetryService::toActionDto).toList();
        }

        List<WellnessCheckin> checkins = checkinRepository.findTop10ByHouseholdIdOrderByCreatedAtDesc(household.getId());
        List<FilterEquipment> filters = filterRepository.findByHouseholdIdOrderByIdAsc(household.getId());

        String latestMood = checkins.isEmpty() ? "FRESH" : checkins.get(0).getMood();
        String trigger = primary != null ? primary.getDominantTrigger() : "Urban Smog";
        Map<String, Object> promptPreview = promptSanitizer.buildSanitizedPayload(
                household.getId(), cityKey, snapped.gridId(),
                status.aqi(), status.grapStage(), trigger, false, members, latestMood, personaFilter
        );

        double baselineInhaled = Math.max(12.0, Math.round((pollutants.pm25() * 1.45 - household.getPm25SavedTotalUg() * 0.25) * 10.0) / 10.0);

        String resolvedLabel = (locationLabel != null && !locationLabel.isBlank())
                ? locationLabel
                : (hasCoords ? "Current GPS (~300m Grid " + snapped.gridId() + ")" : cityDisplayName(cityKey));

        List<DailyHistoryPointDto> history7d = locationWeatherService.build7DayHistory(
                cityKey, status.aqi(), weather, household.getPm25SavedTotalUg(), checkins
        );
        List<FutureOutlookDto> futureOutlook3d = locationWeatherService.build3DayFutureOutlook(
                cityKey, status.aqi(), weather, members
        );

        return new DashboardResponse(
                contextService.isDemoSession(),
                geminiService.isLiveGeminiEnabled() ? "GEMINI_LIVE" : "SMART_RULE_SIMULATOR",
                household.getHouseholdCode(),
                household.getFamilyName(),
                cityKey,
                cityDisplayName(cityKey),
                resolvedLabel,
                hasCoords,
                snapped.fuzzedLat(),
                snapped.fuzzedLon(),
                snapped.gridId(),
                household.isLocationTrackingEnabled(),
                Math.round(household.getPm25SavedTotalUg() * 10.0) / 10.0,
                Math.round(household.getCo2SavedTotalG() * 10.0) / 10.0,
                baselineInhaled,
                weather,
                status,
                pollutants,
                cpcbCalculator.build12HourForecast(baseAqi, inversionSpike),
                history7d,
                futureOutlook3d,
                members.stream().map(this::toMemberDto).toList(),
                hotspots.stream().map(telemetryService::toHotspotDto).toList(),
                telemetryService.buildRouteSegments(hotspots),
                filteredActions,
                checkins.stream().map(c -> new WellnessCheckinDto(
                        c.getId(), c.getMemberId(), c.getMood(), c.getNotes(), c.getAqiAtCheckin(), c.getCreatedAt()
                )).toList(),
                filters.stream().map(f -> new FilterEquipmentDto(
                        f.getId(), f.getEquipmentType(), f.getLabel(), f.getTotalCapacityHours(),
                        Math.round(f.getUsedHours() * 10.0) / 10.0,
                        Math.max(0.0, Math.round((1.0 - (f.getUsedHours() / Math.max(1, f.getTotalCapacityHours()))) * 1000.0) / 10.0)
                )).toList(),
                getCityPresets(),
                promptPreview
        );
    }

    @Transactional
    public List<FamilyMemberDto> getFamilyMembers() {
        Household h = contextService.resolveCurrentHousehold();
        return memberRepository.findByHouseholdIdOrderByIdAsc(h.getId())
                .stream().map(this::toMemberDto).toList();
    }

    @Transactional
    public FamilyMemberDto createFamilyMember(CreateMemberRequest req) {
        Household household = contextService.resolveCurrentHousehold();
        List<FamilyMember> existing = memberRepository.findByHouseholdIdOrderByIdAsc(household.getId());

        String persona = req.personaType().toUpperCase();
        if (!List.of("KID", "ADULT", "SENIOR").contains(persona)) {
            persona = "ADULT";
        }
        char letter = (char) ('A' + Math.min(25, existing.size()));
        String codePrefix = switch (persona) {
            case "SENIOR" -> "Senior";
            case "KID" -> "Kid";
            default -> "Adult";
        };
        double sensitivity = switch (persona) {
            case "SENIOR" -> 1.45;
            case "KID" -> 1.35;
            default -> 1.15;
        };

        FamilyMember member = new FamilyMember();
        member.setHouseholdId(household.getId());
        member.setPersonaType(persona);
        member.setAnonymizedCode("Member_" + letter + ": " + codePrefix + "_" + req.age());
        member.setDisplayName(sanitizePlainText(req.displayName()) + " (" + req.age() + ")");
        member.setAge(req.age());
        member.setHealthConditions(
                req.healthConditions() != null && !req.healthConditions().isBlank()
                        ? sanitizePlainText(req.healthConditions())
                        : "General Urban Smog Protection"
        );
        member.setSensitivityMultiplier(sensitivity);

        MemberUiPreferencesDto prefs = req.uiPreferences() != null
                ? req.uiPreferences()
                : new MemberUiPreferencesDto(
                        "SENIOR".equals(persona),
                        "SENIOR".equals(persona) ? "hi" : "en",
                        "live",
                        "ADULT".equals(persona) ? 12 : 4,
                        false,
                        household.getCityKey()
                );
        member.setUiPreferencesJson(writePreferencesJson(prefs));
        member = memberRepository.save(member);
        return toMemberDto(member);
    }

    @Transactional
    public FamilyMemberDto updateMemberPreferences(Long memberId, MemberUiPreferencesDto prefs) {
        Household household = contextService.resolveCurrentHousehold();
        FamilyMember member = memberRepository.findById(memberId)
                .filter(m -> m.getHouseholdId().equals(household.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Family member not found"));
        member.setUiPreferencesJson(writePreferencesJson(prefs));
        member = memberRepository.save(member);
        return toMemberDto(member);
    }

    @Transactional
    public void deleteFamilyMember(Long memberId) {
        Household household = contextService.resolveCurrentHousehold();
        List<FamilyMember> all = memberRepository.findByHouseholdIdOrderByIdAsc(household.getId());
        if (all.size() <= 1) {
            throw new IllegalArgumentException("Household must retain at least one family member.");
        }
        FamilyMember member = all.stream()
                .filter(m -> m.getId().equals(memberId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Family member not found"));
        memberRepository.delete(member);
    }

    public FamilyMemberDto toMemberDto(FamilyMember m) {
        return new FamilyMemberDto(
                m.getId(), m.getPersonaType(), m.getAnonymizedCode(),
                m.getDisplayName(), m.getAge(), m.getHealthConditions(),
                m.getSensitivityMultiplier(), readPreferencesJson(m.getUiPreferencesJson(), m.getPersonaType())
        );
    }

    private MemberUiPreferencesDto readPreferencesJson(String json, String personaType) {
        try {
            if (json != null && !json.isBlank()) {
                return objectMapper.readValue(json, MemberUiPreferencesDto.class);
            }
        } catch (Exception ignored) {
        }
        return new MemberUiPreferencesDto("SENIOR".equals(personaType), "en", "live", 10, false, "DELHI");
    }

    private String writePreferencesJson(MemberUiPreferencesDto prefs) {
        try {
            return objectMapper.writeValueAsString(prefs);
        } catch (Exception e) {
            return "{\"seniorMode\":false,\"lang\":\"en\",\"activeTab\":\"live\",\"commuteKm\":10,\"compactMap\":false}";
        }
    }

    @Transactional
    public ActionCompletionResponse updateActionStatus(Long actionId, String newStatus) {
        Household household = contextService.resolveCurrentHousehold();
        ActionRecommendation action = actionRepository.findById(actionId)
                .filter(a -> a.getHouseholdId().equals(household.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Action not found for household"));

        String normalized = newStatus.toUpperCase();
        String prev = action.getStatus();
        action.setStatus(normalized);

        if ("COMPLETED".equals(normalized) && !"COMPLETED".equals(prev)) {
            action.setCompletedAt(Instant.now());
            household.setPm25SavedTotalUg(household.getPm25SavedTotalUg() + action.getEstimatedPm25SavedUg());
            household.setCo2SavedTotalG(household.getCo2SavedTotalG() + action.getEstimatedCo2SavedG());
            householdRepository.save(household);
        }
        actionRepository.save(action);

        List<WellnessCheckin> checkins = checkinRepository.findTop10ByHouseholdIdOrderByCreatedAtDesc(household.getId());
        String latestMood = checkins.isEmpty() ? "FRESH" : checkins.get(0).getMood();

        String noteEn = "Completed! Avoided +" + Math.round(action.getEstimatedPm25SavedUg())
                + " µg PM2.5 lung load" + (action.getEstimatedCo2SavedG() > 0 ? " and " + Math.round(action.getEstimatedCo2SavedG()) + "g CO2." : ".")
                + ("BREATHLESS".equals(latestMood) ? " Because recent check-in noted breathlessness, indoor HEPA & steam priorities are boosted." : "");
        String noteHi = "शाबाश! आपने +" + Math.round(action.getEstimatedPm25SavedUg())
                + " µg PM2.5 धुएं से परिवार को बचाया।";

        List<ActionDto> actions = actionRepository.findByHouseholdIdOrderByPriorityAscCreatedAtDesc(household.getId())
                .stream().limit(3).map(telemetryService::toActionDto).toList();

        double inhaledEstimate = Math.max(15.0, 260.0 - household.getPm25SavedTotalUg() * 0.45);

        return new ActionCompletionResponse(
                telemetryService.toActionDto(action),
                Math.round(household.getPm25SavedTotalUg() * 10.0) / 10.0,
                Math.round(household.getCo2SavedTotalG() * 10.0) / 10.0,
                Math.round(inhaledEstimate * 10.0) / 10.0,
                noteEn,
                noteHi,
                actions
        );
    }

    @Transactional
    public List<ActionDto> refreshAiActions(String cityKey, String personaFilter) {
        Household household = contextService.resolveCurrentHousehold();
        String effectiveCity = (cityKey != null && !cityKey.isBlank()) ? cityKey.toUpperCase() : household.getCityKey();
        List<AqiHotspot> hotspots = hotspotRepository.findActiveByCityKey(effectiveCity, Instant.now());
        AqiHotspot primary = hotspots.isEmpty() ? null : hotspots.get(0);
        int aqi = primary != null ? primary.getAqi() : 250;
        CpcbStatusDto status = cpcbCalculator.evaluateStatus(aqi, personaFilter, false);

        List<FamilyMember> members = memberRepository.findByHouseholdIdOrderByIdAsc(household.getId());
        List<WellnessCheckin> checkins = checkinRepository.findTop10ByHouseholdIdOrderByCreatedAtDesc(household.getId());
        String latestMood = checkins.isEmpty() ? "FRESH" : checkins.get(0).getMood();

        List<ActionRecommendation> pending = actionRepository.findByHouseholdIdAndStatusOrderByPriorityAsc(household.getId(), "PENDING");
        actionRepository.deleteAll(pending);

        List<ActionRecommendation> fresh = geminiService.generatePrioritizedActions(
                household.getId(), effectiveCity, primary != null ? primary.getGridId() : household.getHomeGridId(),
                aqi, status.grapStage(), primary != null ? primary.getDominantTrigger() : "Urban Smog",
                false, false, members, latestMood, personaFilter
        );
        return actionRepository.saveAll(fresh).stream().map(telemetryService::toActionDto).toList();
    }

    @Transactional
    public WellnessCheckinDto recordCheckin(WellnessCheckinRequest req) {
        Household household = contextService.resolveCurrentHousehold();
        WellnessCheckin checkin = new WellnessCheckin();
        checkin.setHouseholdId(household.getId());
        checkin.setMemberId(req.memberId());
        checkin.setMood(req.mood().toUpperCase());
        checkin.setNotes(req.notes());
        checkin.setAqiAtCheckin(req.aqiAtCheckin() > 0 ? req.aqiAtCheckin() : 280);
        checkin = checkinRepository.save(checkin);

        if ("BREATHLESS".equalsIgnoreCase(req.mood()) || "MILD_IRRITATION".equalsIgnoreCase(req.mood())) {
            refreshAiActions(household.getCityKey(), "ALL");
        }

        return new WellnessCheckinDto(
                checkin.getId(), checkin.getMemberId(), checkin.getMood(),
                checkin.getNotes(), checkin.getAqiAtCheckin(), checkin.getCreatedAt()
        );
    }

    @Transactional
    public FilterEquipmentDto updateFilterLog(FilterLogRequest req) {
        Household household = contextService.resolveCurrentHousehold();
        FilterEquipment equipment = filterRepository.findById(req.equipmentId())
                .filter(f -> f.getHouseholdId().equals(household.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Filter equipment not found"));

        if (req.resetReplaced()) {
            equipment.setUsedHours(0.0);
            equipment.setLastReplacedAt(Instant.now());
        } else {
            equipment.setUsedHours(Math.min(equipment.getTotalCapacityHours(), equipment.getUsedHours() + Math.max(0, req.addHours())));
        }
        equipment = filterRepository.save(equipment);
        return new FilterEquipmentDto(
                equipment.getId(), equipment.getEquipmentType(), equipment.getLabel(),
                equipment.getTotalCapacityHours(),
                Math.round(equipment.getUsedHours() * 10.0) / 10.0,
                Math.max(0.0, Math.round((1.0 - (equipment.getUsedHours() / Math.max(1, equipment.getTotalCapacityHours()))) * 1000.0) / 10.0)
        );
    }

    @Transactional
    public HotspotDto createCommunityHazardPin(HazardPinRequest req) {
        String cityKey = req.cityKey().toUpperCase();
        GeoHashUtil.SnappedGrid snapped = geoHashUtil.snapTo300mGrid(cityKey, req.lat(), req.lon());

        String cleanLabel = sanitizePlainText(req.label());
        String cleanTrigger = sanitizePlainText(req.triggerType());
        AqiHotspot pin = new AqiHotspot();
        pin.setCityKey(cityKey);
        pin.setGridId(snapped.gridId());
        pin.setLat(snapped.fuzzedLat());
        pin.setLon(snapped.fuzzedLon());
        pin.setStationName(!cleanLabel.isBlank()
                ? "Community Pin: " + cleanLabel
                : "Community Pin: " + cleanTrigger);
        pin.setDominantTrigger(cleanTrigger.isBlank() ? "Community Smoke Report" : cleanTrigger);
        pin.setAqi(365);
        pin.setPm25(195.0);
        pin.setPm10(340.0);
        pin.setNo2(68.0);
        pin.setSo2(24.0);
        pin.setCo(2.9);
        pin.setO3(35.0);
        pin.setHazardPin(true);
        pin.setExpiresAt(Instant.now().plus(4, ChronoUnit.HOURS));
        pin = hotspotRepository.save(pin);
        return telemetryService.toHotspotDto(pin);
    }

    @Transactional
    public Map<String, Object> exportHouseholdData() {
        Household h = contextService.resolveCurrentHousehold();
        Map<String, Object> export = new LinkedHashMap<>();
        export.put("dpdpNotice", "Exported under Digital Personal Data Protection (DPDP) Act Right to Access.");
        export.put("exportedAt", Instant.now().toString());
        export.put("household", Map.of(
                "code", h.getHouseholdCode(),
                "familyName", h.getFamilyName(),
                "cityKey", h.getCityKey(),
                "homeGridId", h.getHomeGridId(),
                "locationTrackingEnabled", h.isLocationTrackingEnabled(),
                "pm25SavedTotalUg", h.getPm25SavedTotalUg(),
                "co2SavedTotalG", h.getCo2SavedTotalG()
        ));
        export.put("members", memberRepository.findByHouseholdIdOrderByIdAsc(h.getId()).stream().map(this::toMemberDto).toList());
        export.put("telemetryLogs", telemetryLogRepository.findTop15ByHouseholdIdOrderByRecordedAtDesc(h.getId()));
        export.put("actions", actionRepository.findByHouseholdIdOrderByPriorityAscCreatedAtDesc(h.getId()));
        export.put("wellnessCheckins", checkinRepository.findTop10ByHouseholdIdOrderByCreatedAtDesc(h.getId()));
        return export;
    }

    @Transactional
    public void updatePrivacySettings(boolean locationTrackingEnabled) {
        Household h = contextService.resolveCurrentHousehold();
        h.setLocationTrackingEnabled(locationTrackingEnabled);
        householdRepository.save(h);
    }

    @Transactional
    public void forgetHouseholdData() {
        Household h = contextService.resolveCurrentHousehold();
        Long id = h.getId();
        telemetryLogRepository.deleteByHouseholdId(id);
        actionRepository.deleteByHouseholdId(id);
        checkinRepository.deleteByHouseholdId(id);
        filterRepository.deleteByHouseholdId(id);
        memberRepository.deleteByHouseholdId(id);
        if (!HouseholdContextService.DEMO_HOUSEHOLD_CODE.equals(h.getHouseholdCode())) {
            userAccountRepository.deleteByHouseholdId(id);
        }
        householdRepository.delete(h);
    }

    private String sanitizePlainText(String raw) {
        if (raw == null) return "";
        return raw.replace("<", "").replace(">", "").replaceAll("[\\r\\n\\t]+", " ").trim();
    }

    public List<CityPresetDto> getCityPresets() {
        return List.of(
                buildCityPreset("DELHI", "Delhi", "Anand Vihar ISBT", 28.6469, 77.3164, 386),
                buildCityPreset("BENGALURU", "Bengaluru", "Silk Board / Kengeri", 12.9177, 77.6238, 178),
                buildCityPreset("MUMBAI", "Mumbai", "BKC", 19.0653, 72.8681, 214),
                buildCityPreset("KOLKATA", "Kolkata", "Ballygunge", 22.5305, 88.3639, 276),
                buildCityPreset("PUNE", "Pune", "Shivajinagar", 18.5308, 73.8475, 162)
        );
    }

    private CityPresetDto buildCityPreset(String key, String name, String zone, double lat, double lon, int fallbackAqi) {
        List<AqiHotspot> list = hotspotRepository.findActiveByCityKey(key, Instant.now());
        int aqi = list.isEmpty() ? fallbackAqi : list.get(0).getAqi();
        return new CityPresetDto(key, name, zone, lat, lon, aqi);
    }

    private String cityDisplayName(String cityKey) {
        return switch (cityKey.toUpperCase()) {
            case "DELHI" -> "Delhi (Anand Vihar)";
            case "BENGALURU" -> "Bengaluru (Silk Board)";
            case "MUMBAI" -> "Mumbai (BKC)";
            case "KOLKATA" -> "Kolkata (Ballygunge)";
            case "PUNE" -> "Pune (Shivajinagar)";
            default -> cityKey;
        };
    }
}
