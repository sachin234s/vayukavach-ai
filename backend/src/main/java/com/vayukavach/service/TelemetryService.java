package com.vayukavach.service;

import com.vayukavach.config.CacheConfig;
import com.vayukavach.domain.ActionRecommendation;
import com.vayukavach.domain.AqiHotspot;
import com.vayukavach.domain.FamilyMember;
import com.vayukavach.domain.Household;
import com.vayukavach.domain.TelemetryLog;
import com.vayukavach.domain.WellnessCheckin;
import com.vayukavach.dto.DashboardDtos.CpcbStatusDto;
import com.vayukavach.dto.HouseholdDtos.ActionDto;
import com.vayukavach.dto.TelemetryDtos.HotspotDto;
import com.vayukavach.dto.TelemetryDtos.RouteSegmentDto;
import com.vayukavach.dto.TelemetryDtos.TelemetryEvaluateRequest;
import com.vayukavach.dto.TelemetryDtos.TelemetryEvaluateResponse;
import com.vayukavach.repository.ActionRecommendationRepository;
import com.vayukavach.repository.AqiHotspotRepository;
import com.vayukavach.repository.FamilyMemberRepository;
import com.vayukavach.repository.TelemetryLogRepository;
import com.vayukavach.repository.WellnessCheckinRepository;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Evaluates moving telemetry vectors against nearby AQI hotspots using pure SQL Haversine queries
 * and dispatches real-time SSE alerts alongside Green Corridor routing recommendations.
 */
@Service
public class TelemetryService {

    public record EphemeralGpsVector(double lat, double lon, double speedKmh, double headingDeg, Instant ts) {}

    private record AlertCopy(String titleEn, String titleHi, String msgEn, String msgHi) {}

    private static final double SEARCH_RADIUS_KM = 2.5;
    private static final double INTERCEPTION_RADIUS_KM = 1.8;

    private final AqiHotspotRepository hotspotRepository;
    private final TelemetryLogRepository telemetryLogRepository;
    private final FamilyMemberRepository memberRepository;
    private final ActionRecommendationRepository actionRepository;
    private final WellnessCheckinRepository checkinRepository;
    private final GeoHashUtil geoHashUtil;
    private final CpcbAqiCalculator cpcbCalculator;
    private final GeminiGenAiService geminiService;
    private final SseAlertService sseAlertService;
    private final CacheManager cacheManager;
    private final DtoMapper dtoMapper;

    public TelemetryService(
            AqiHotspotRepository hotspotRepository,
            TelemetryLogRepository telemetryLogRepository,
            FamilyMemberRepository memberRepository,
            ActionRecommendationRepository actionRepository,
            WellnessCheckinRepository checkinRepository,
            GeoHashUtil geoHashUtil,
            CpcbAqiCalculator cpcbCalculator,
            GeminiGenAiService geminiService,
            SseAlertService sseAlertService,
            CacheManager cacheManager,
            DtoMapper dtoMapper) {
        this.hotspotRepository = hotspotRepository;
        this.telemetryLogRepository = telemetryLogRepository;
        this.memberRepository = memberRepository;
        this.actionRepository = actionRepository;
        this.checkinRepository = checkinRepository;
        this.geoHashUtil = geoHashUtil;
        this.cpcbCalculator = cpcbCalculator;
        this.geminiService = geminiService;
        this.sseAlertService = sseAlertService;
        this.cacheManager = cacheManager;
        this.dtoMapper = dtoMapper;
    }

    /**
     * Evaluates an incoming household movement/static vector, updates anonymized grid logs,
     * refreshes AI actions, and pushes real-time SSE alerts when hazards are intercepted.
     */
    @Transactional
    public TelemetryEvaluateResponse evaluate(Household household, TelemetryEvaluateRequest req) {
        String cityKey = (req.cityKey() == null || req.cityKey().isBlank())
                ? household.getCityKey() : req.cityKey().toUpperCase();
        List<AqiHotspot> cityHotspots = hotspotRepository.findActiveByCityKey(cityKey, Instant.now());

        double lat = (req.lat() == 0.0 && req.lon() == 0.0 && !cityHotspots.isEmpty())
                ? cityHotspots.get(0).getLat() : req.lat();
        double lon = (req.lat() == 0.0 && req.lon() == 0.0 && !cityHotspots.isEmpty())
                ? cityHotspots.get(0).getLon() : req.lon();

        cacheEphemeralVector(household, lat, lon, req);
        GeoHashUtil.SnappedGrid snapped = geoHashUtil.snapTo300mGrid(cityKey, lat, lon);

        List<AqiHotspot> nearby = findNearbyHotspots(lat, lon, cityHotspots);
        AqiHotspot interceptedHotspot = req.isMoving()
                ? findMovingInterceptionTarget(lat, lon, req.headingDeg(), nearby, cityHotspots)
                : null;
        boolean movingInterception = interceptedHotspot != null && interceptedHotspot.getAqi() >= 250;

        int baseAqi = computeTelemetryAqi(nearby, interceptedHotspot, movingInterception, req.simulateInversionSpike());
        CpcbStatusDto status = cpcbCalculator.evaluateStatus(baseAqi, req.focusPersona(), req.simulateInversionSpike());
        persistGridTelemetry(household, snapped, cityKey, status, nearby);

        String trigger = resolveTrigger(movingInterception, interceptedHotspot, req.simulateInversionSpike(), nearby);
        List<ActionRecommendation> savedActions = refreshAndSaveActions(
                household.getId(), cityKey, snapped.gridId(), status, trigger,
                movingInterception, req.simulateInversionSpike(), req.focusPersona());

        AlertCopy alertCopy = buildAndDispatchAlert(
                household.getId(), snapped.gridId(), status, movingInterception, interceptedHotspot, req.simulateInversionSpike());

        return new TelemetryEvaluateResponse(
                snapped.gridId(),
                snapped.fuzzedLat(),
                snapped.fuzzedLon(),
                status.aqi(),
                status.category(),
                status.grapStage(),
                movingInterception,
                req.simulateInversionSpike(),
                alertCopy.titleEn(),
                alertCopy.titleHi(),
                alertCopy.msgEn(),
                alertCopy.msgHi(),
                nearby.stream().map(this::toHotspotDto).toList(),
                buildRouteSegments(cityHotspots),
                savedActions.stream().map(this::toActionDto).toList()
        );
    }

    /**
     * Constructs polluted highway vs. clean Green Corridor route segments for the interactive map.
     */
    public List<RouteSegmentDto> buildRouteSegments(List<AqiHotspot> hotspots) {
        if (hotspots.size() < 2) {
            return List.of();
        }
        AqiHotspot primary = hotspots.get(0);
        AqiHotspot polluted = hotspots.stream().max(Comparator.comparingInt(AqiHotspot::getAqi)).orElse(primary);
        AqiHotspot cleanest = hotspots.stream().min(Comparator.comparingInt(AqiHotspot::getAqi)).orElse(primary);

        List<RouteSegmentDto> routes = new ArrayList<>(2);
        routes.add(new RouteSegmentDto(
                "Direct Highway Route (Avoid — Heavy Idling)",
                "POLLUTED",
                polluted.getAqi(),
                List.of(
                        List.of(primary.getLat(), primary.getLon()),
                        List.of((primary.getLat() + polluted.getLat()) / 2 + 0.002, (primary.getLon() + polluted.getLon()) / 2 + 0.002),
                        List.of(polluted.getLat(), polluted.getLon())
                )
        ));
        routes.add(new RouteSegmentDto(
                "VayuKavach Green Corridor (Recommended)",
                "SAFE",
                cleanest.getAqi(),
                List.of(
                        List.of(primary.getLat(), primary.getLon()),
                        List.of((primary.getLat() + cleanest.getLat()) / 2 - 0.0025, (primary.getLon() + cleanest.getLon()) / 2 - 0.002),
                        List.of(cleanest.getLat(), cleanest.getLon())
                )
        ));
        return routes;
    }

    public HotspotDto toHotspotDto(AqiHotspot h) {
        return dtoMapper.toHotspotDto(h);
    }

    public ActionDto toActionDto(ActionRecommendation a) {
        return dtoMapper.toActionDto(a);
    }

    private void cacheEphemeralVector(Household household, double lat, double lon, TelemetryEvaluateRequest req) {
        if (!household.isLocationTrackingEnabled()) {
            return;
        }
        Cache vectorCache = cacheManager.getCache(CacheConfig.CACHE_GPS_VECTORS);
        if (vectorCache != null) {
            vectorCache.put(household.getId(), new EphemeralGpsVector(lat, lon, req.speedKmh(), req.headingDeg(), Instant.now()));
        }
    }

    private List<AqiHotspot> findNearbyHotspots(double lat, double lon, List<AqiHotspot> cityHotspots) {
        double[] box = geoHashUtil.boundingBox(lat, lon, SEARCH_RADIUS_KM);
        List<AqiHotspot> nearby = hotspotRepository.findHotspotsWithinRadius(
                lat, lon, box[0], box[1], box[2], box[3], SEARCH_RADIUS_KM, Instant.now());
        return nearby.isEmpty() ? cityHotspots : nearby;
    }

    private AqiHotspot findMovingInterceptionTarget(
            double lat, double lon, double headingDeg, List<AqiHotspot> nearby, List<AqiHotspot> cityHotspots) {
        for (AqiHotspot h : nearby) {
            double distKm = geoHashUtil.haversineKm(lat, lon, h.getLat(), h.getLon());
            boolean ahead = geoHashUtil.isAheadAlongHeading(lat, lon, headingDeg, h.getLat(), h.getLon());
            if (distKm <= INTERCEPTION_RADIUS_KM && h.getAqi() > 250 && (ahead || distKm <= 0.6)) {
                return h;
            }
        }
        return cityHotspots.stream()
                .filter(h -> h.getAqi() >= 250)
                .findFirst()
                .orElse(cityHotspots.isEmpty() ? null : cityHotspots.get(0));
    }

    private int computeTelemetryAqi(
            List<AqiHotspot> nearby, AqiHotspot intercepted, boolean movingInterception, boolean simulateInversion) {
        int baseAqi = nearby.isEmpty() ? 240 : nearby.get(0).getAqi();
        if (simulateInversion) {
            baseAqi = Math.min(488, Math.max(baseAqi + 95, 415));
        }
        if (movingInterception && intercepted != null) {
            baseAqi = Math.max(baseAqi, intercepted.getAqi());
        }
        return baseAqi;
    }

    private void persistGridTelemetry(
            Household household, GeoHashUtil.SnappedGrid snapped, String cityKey,
            CpcbStatusDto status, List<AqiHotspot> nearby) {
        if (!household.isLocationTrackingEnabled()) {
            return;
        }
        TelemetryLog logEntry = new TelemetryLog();
        logEntry.setHouseholdId(household.getId());
        logEntry.setGridId(snapped.gridId());
        logEntry.setFuzzedLat(snapped.fuzzedLat());
        logEntry.setFuzzedLon(snapped.fuzzedLon());
        logEntry.setCityKey(cityKey);
        logEntry.setAqi(status.aqi());
        logEntry.setPm25(nearby.isEmpty() ? 140.0 : nearby.get(0).getPm25());
        logEntry.setGrapStage(status.grapStage());
        telemetryLogRepository.save(logEntry);
    }

    private String resolveTrigger(
            boolean movingInterception, AqiHotspot intercepted, boolean simulateInversion, List<AqiHotspot> nearby) {
        if (movingInterception && intercepted != null) {
            return intercepted.getDominantTrigger();
        }
        if (simulateInversion) {
            return "7 PM Thermal Inversion Boundary Drop";
        }
        return nearby.isEmpty() ? "Urban PM2.5 Accumulation" : nearby.get(0).getDominantTrigger();
    }

    private List<ActionRecommendation> refreshAndSaveActions(
            Long householdId, String cityKey, String gridId, CpcbStatusDto status,
            String trigger, boolean movingInterception, boolean inversionSpike, String focusPersona) {
        List<FamilyMember> members = memberRepository.findByHouseholdIdOrderByIdAsc(householdId);
        List<WellnessCheckin> checkins = checkinRepository.findTop10ByHouseholdIdOrderByCreatedAtDesc(householdId);
        String latestMood = checkins.isEmpty() ? "FRESH" : checkins.get(0).getMood();

        List<ActionRecommendation> generated = geminiService.generatePrioritizedActions(
                householdId, cityKey, gridId, status.aqi(), status.grapStage(),
                trigger, movingInterception, inversionSpike, members, latestMood, focusPersona);

        List<ActionRecommendation> existingPending =
                actionRepository.findByHouseholdIdAndStatusOrderByPriorityAsc(householdId, "PENDING");
        actionRepository.deleteAll(existingPending);
        return actionRepository.saveAll(generated);
    }

    private AlertCopy buildAndDispatchAlert(
            Long householdId, String gridId, CpcbStatusDto status,
            boolean movingInterception, AqiHotspot intercepted, boolean inversionSpike) {
        if (movingInterception && intercepted != null) {
            AlertCopy copy = new AlertCopy(
                    "Smog Hotspot Ahead (" + intercepted.getAqi() + " AQI)",
                    "आगे स्मॉग हॉटस्पॉट (" + intercepted.getAqi() + " AQI)",
                    "Entering " + intercepted.getStationName() + " (" + intercepted.getDominantTrigger()
                            + "). Green bypass corridor reduces PM2.5 load by ~42%.",
                    intercepted.getStationName() + " की ओर बढ़ रहे हैं। हरे वैकल्पिक मार्ग से जाएं और एन95 मास्क जांचें।"
            );
            pushSse(householdId, "MOVING_INTERCEPTION", status.aqi(), status.grapStage(), copy);
            return copy;
        }
        if (inversionSpike) {
            AlertCopy copy = new AlertCopy(
                    "7 PM Thermal Inversion Alert (" + status.aqi() + " AQI)",
                    "शाम 7 बजे थर्मल इन्वर्जन चेतावनी (" + status.aqi() + " AQI)",
                    "AQI projected to enter " + status.category() + " (" + status.grapStage()
                            + "). Seal door gaps with damp cloth & run kitchen exhaust before dusk.",
                    "शाम को AQI " + status.categoryHi() + " स्तर पर जाने की संभावना है। दरवाज़े सील करें और भाप/गीला पोंछा अपनाएं।"
            );
            pushSse(householdId, "INVERSION_SPIKE", status.aqi(), status.grapStage(), copy);
            return copy;
        }
        return new AlertCopy(
                "Air Quality Telemetry Updated",
                "वायु गुणवत्ता अपडेट",
                "Grid " + gridId + " evaluated at AQI " + status.aqi() + " (" + status.category() + ").",
                "ग्रिड " + gridId + " का AQI " + status.aqi() + " (" + status.categoryHi() + ") है।"
        );
    }

    private void pushSse(Long householdId, String alertType, int aqi, String grapStage, AlertCopy copy) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("alertType", alertType);
        payload.put("aqi", aqi);
        payload.put("grapStage", grapStage);
        payload.put("titleEn", copy.titleEn());
        payload.put("titleHi", copy.titleHi());
        payload.put("messageEn", copy.msgEn());
        payload.put("messageHi", copy.msgHi());
        payload.put("timestamp", Instant.now().toString());
        sseAlertService.pushAlert(householdId, "smog-alert", payload);
    }
}
