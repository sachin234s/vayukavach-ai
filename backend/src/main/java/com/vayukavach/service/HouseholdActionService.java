package com.vayukavach.service;

import com.vayukavach.domain.ActionRecommendation;
import com.vayukavach.domain.AqiHotspot;
import com.vayukavach.domain.FamilyMember;
import com.vayukavach.domain.FilterEquipment;
import com.vayukavach.domain.Household;
import com.vayukavach.domain.WellnessCheckin;
import com.vayukavach.dto.DashboardDtos.CpcbStatusDto;
import com.vayukavach.dto.HouseholdDtos.ActionCompletionResponse;
import com.vayukavach.dto.HouseholdDtos.ActionDto;
import com.vayukavach.dto.HouseholdDtos.FilterEquipmentDto;
import com.vayukavach.dto.HouseholdDtos.FilterLogRequest;
import com.vayukavach.dto.HouseholdDtos.WellnessCheckinDto;
import com.vayukavach.dto.HouseholdDtos.WellnessCheckinRequest;
import com.vayukavach.dto.TelemetryDtos.HazardPinRequest;
import com.vayukavach.dto.TelemetryDtos.HotspotDto;
import com.vayukavach.repository.ActionRecommendationRepository;
import com.vayukavach.repository.AqiHotspotRepository;
import com.vayukavach.repository.FamilyMemberRepository;
import com.vayukavach.repository.FilterEquipmentRepository;
import com.vayukavach.repository.HouseholdRepository;
import com.vayukavach.repository.WellnessCheckinRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Handles household protective actions, GenAI refresh, symptom check-ins, filter wear, and hazard pins.
 */
@Service
public class HouseholdActionService {

    private static final int DEFAULT_PIN_AQI = 365;
    private static final int PIN_TTL_HOURS = 4;

    private final HouseholdContextService contextService;
    private final HouseholdRepository householdRepository;
    private final FamilyMemberRepository memberRepository;
    private final AqiHotspotRepository hotspotRepository;
    private final ActionRecommendationRepository actionRepository;
    private final WellnessCheckinRepository checkinRepository;
    private final FilterEquipmentRepository filterRepository;
    private final CpcbAqiCalculator cpcbCalculator;
    private final GeminiGenAiService geminiService;
    private final GeoHashUtil geoHashUtil;
    private final DtoMapper dtoMapper;

    public HouseholdActionService(
            HouseholdContextService contextService,
            HouseholdRepository householdRepository,
            FamilyMemberRepository memberRepository,
            AqiHotspotRepository hotspotRepository,
            ActionRecommendationRepository actionRepository,
            WellnessCheckinRepository checkinRepository,
            FilterEquipmentRepository filterRepository,
            CpcbAqiCalculator cpcbCalculator,
            GeminiGenAiService geminiService,
            GeoHashUtil geoHashUtil,
            DtoMapper dtoMapper) {
        this.contextService = contextService;
        this.householdRepository = householdRepository;
        this.memberRepository = memberRepository;
        this.hotspotRepository = hotspotRepository;
        this.actionRepository = actionRepository;
        this.checkinRepository = checkinRepository;
        this.filterRepository = filterRepository;
        this.cpcbCalculator = cpcbCalculator;
        this.geminiService = geminiService;
        this.geoHashUtil = geoHashUtil;
        this.dtoMapper = dtoMapper;
    }

    /**
     * Marks an action as COMPLETED or PENDING and credits cumulative PM2.5 / CO2 savings.
     */
    @Transactional
    public ActionCompletionResponse updateActionStatus(Long actionId, String newStatus) {
        Household household = contextService.resolveCurrentHousehold();
        ActionRecommendation action = actionRepository.findById(actionId)
                .filter(a -> a.getHouseholdId().equals(household.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Action not found for household"));

        String normalized = newStatus.toUpperCase();
        String previous = action.getStatus();
        action.setStatus(normalized);

        if ("COMPLETED".equals(normalized) && !"COMPLETED".equals(previous)) {
            action.setCompletedAt(Instant.now());
            household.setPm25SavedTotalUg(household.getPm25SavedTotalUg() + action.getEstimatedPm25SavedUg());
            household.setCo2SavedTotalG(household.getCo2SavedTotalG() + action.getEstimatedCo2SavedG());
            householdRepository.save(household);
        }
        actionRepository.save(action);

        List<WellnessCheckin> checkins = checkinRepository.findTop10ByHouseholdIdOrderByCreatedAtDesc(household.getId());
        String latestMood = checkins.isEmpty() ? "FRESH" : checkins.get(0).getMood();

        String noteEn = buildCompletionNoteEn(action, latestMood);
        String noteHi = "शाबाश! आपने +" + Math.round(action.getEstimatedPm25SavedUg())
                + " µg PM2.5 धुएं से परिवार को बचाया।";

        List<ActionDto> topActions = actionRepository.findByHouseholdIdOrderByPriorityAscCreatedAtDesc(household.getId())
                .stream()
                .limit(3)
                .map(dtoMapper::toActionDto)
                .toList();

        double inhaledEstimate = Math.max(15.0, 260.0 - household.getPm25SavedTotalUg() * 0.45);
        return new ActionCompletionResponse(
                dtoMapper.toActionDto(action),
                dtoMapper.round1(household.getPm25SavedTotalUg()),
                dtoMapper.round1(household.getCo2SavedTotalG()),
                dtoMapper.round1(inhaledEstimate),
                noteEn,
                noteHi,
                topActions
        );
    }

    /**
     * Regenerates top 3 bilingual actions via Gemini (or deterministic rule fallback) for current context.
     */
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

        List<ActionRecommendation> pending = actionRepository.findByHouseholdIdAndStatusOrderByPriorityAsc(
                household.getId(), "PENDING");
        actionRepository.deleteAll(pending);

        List<ActionRecommendation> fresh = geminiService.generatePrioritizedActions(
                household.getId(),
                effectiveCity,
                primary != null ? primary.getGridId() : household.getHomeGridId(),
                aqi,
                status.grapStage(),
                primary != null ? primary.getDominantTrigger() : "Urban Smog",
                false,
                false,
                members,
                latestMood,
                personaFilter
        );
        return actionRepository.saveAll(fresh).stream().map(dtoMapper::toActionDto).toList();
    }

    /**
     * Logs a family symptom check-in and triggers symptom-adaptive AI refresh when irritation is reported.
     */
    @Transactional
    public WellnessCheckinDto recordCheckin(WellnessCheckinRequest req) {
        Household household = contextService.resolveCurrentHousehold();
        WellnessCheckin checkin = new WellnessCheckin();
        checkin.setHouseholdId(household.getId());
        checkin.setMemberId(req.memberId());
        checkin.setMood(req.mood().toUpperCase());
        checkin.setNotes(dtoMapper.sanitizePlainText(req.notes()));
        checkin.setAqiAtCheckin(req.aqiAtCheckin() > 0 ? req.aqiAtCheckin() : 280);
        checkin = checkinRepository.save(checkin);

        if ("BREATHLESS".equalsIgnoreCase(req.mood()) || "MILD_IRRITATION".equalsIgnoreCase(req.mood())) {
            refreshAiActions(household.getCityKey(), "ALL");
        }
        return dtoMapper.toCheckinDto(checkin);
    }

    /**
     * Increments usage hours or resets replacement counter on N95/HEPA filter equipment.
     */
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
            double updatedHours = equipment.getUsedHours() + Math.max(0, req.addHours());
            equipment.setUsedHours(Math.min(equipment.getTotalCapacityHours(), updatedHours));
        }
        return dtoMapper.toFilterDto(filterRepository.save(equipment));
    }

    /**
     * Drops a 4-hour ephemeral community smoke hazard pin snapped to a 300m geohash grid.
     */
    @Transactional
    public HotspotDto createCommunityHazardPin(HazardPinRequest req) {
        String cityKey = req.cityKey().toUpperCase();
        GeoHashUtil.SnappedGrid snapped = geoHashUtil.snapTo300mGrid(cityKey, req.lat(), req.lon());

        String cleanLabel = dtoMapper.sanitizePlainText(req.label());
        String cleanTrigger = dtoMapper.sanitizePlainText(req.triggerType());
        AqiHotspot pin = new AqiHotspot();
        pin.setCityKey(cityKey);
        pin.setGridId(snapped.gridId());
        pin.setLat(snapped.fuzzedLat());
        pin.setLon(snapped.fuzzedLon());
        pin.setStationName(!cleanLabel.isBlank() ? "Community Pin: " + cleanLabel : "Community Pin: " + cleanTrigger);
        pin.setDominantTrigger(cleanTrigger.isBlank() ? "Community Smoke Report" : cleanTrigger);
        pin.setAqi(DEFAULT_PIN_AQI);
        pin.setPm25(195.0);
        pin.setPm10(340.0);
        pin.setNo2(68.0);
        pin.setSo2(24.0);
        pin.setCo(2.9);
        pin.setO3(35.0);
        pin.setHazardPin(true);
        pin.setExpiresAt(Instant.now().plus(PIN_TTL_HOURS, ChronoUnit.HOURS));
        return dtoMapper.toHotspotDto(hotspotRepository.save(pin));
    }

    private String buildCompletionNoteEn(ActionRecommendation action, String latestMood) {
        String co2Suffix = action.getEstimatedCo2SavedG() > 0
                ? " and " + Math.round(action.getEstimatedCo2SavedG()) + "g CO2."
                : ".";
        String respiratoryNote = "BREATHLESS".equals(latestMood)
                ? " Because recent check-in noted breathlessness, indoor HEPA & steam priorities are boosted."
                : "";
        return "Completed! Avoided +" + Math.round(action.getEstimatedPm25SavedUg())
                + " µg PM2.5 lung load" + co2Suffix + respiratoryNote;
    }
}
