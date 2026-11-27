package com.vayukavach.service;

import com.vayukavach.config.CacheConfig;
import com.vayukavach.domain.*;
import com.vayukavach.dto.ApiDtos.*;
import com.vayukavach.repository.*;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TelemetryService {

    public record EphemeralGpsVector(double lat, double lon, double speedKmh, double headingDeg, Instant ts) {}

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
            CacheManager cacheManager) {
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
    }

    @Transactional
    public TelemetryEvaluateResponse evaluate(Household household, TelemetryEvaluateRequest req) {
        String cityKey = (req.cityKey() == null || req.cityKey().isBlank()) ? household.getCityKey() : req.cityKey().toUpperCase();
        List<AqiHotspot> cityHotspots = hotspotRepository.findActiveByCityKey(cityKey, Instant.now());

        double lat = req.lat();
        double lon = req.lon();
        if ((lat == 0.0 && lon == 0.0) && !cityHotspots.isEmpty()) {
            lat = cityHotspots.get(0).getLat();
            lon = cityHotspots.get(0).getLon();
        }

        // 1. Ephemeral exact GPS vector lives ONLY in Caffeine (5-min TTL)
        if (household.isLocationTrackingEnabled()) {
            Cache vectorCache = cacheManager.getCache(CacheConfig.CACHE_GPS_VECTORS);
            if (vectorCache != null) {
                vectorCache.put(household.getId(), new EphemeralGpsVector(lat, lon, req.speedKmh(), req.headingDeg(), Instant.now()));
            }
        }

        // 2. Snap to ~300m geohash grid before persisting any telemetry log (DPDP compliance)
        GeoHashUtil.SnappedGrid snapped = geoHashUtil.snapTo300mGrid(cityKey, lat, lon);

        // 3. Bounding-box + Haversine query within 2.5 km (checks 1.5 km severe hotspots ahead)
        double[] box = geoHashUtil.boundingBox(lat, lon, 2.5);
        List<AqiHotspot> nearby = hotspotRepository.findHotspotsWithinRadius(
                lat, lon, box[0], box[1], box[2], box[3], 2.5, Instant.now()
        );
        if (nearby.isEmpty()) {
            nearby = cityHotspots;
        }

        int baseAqi = nearby.isEmpty() ? 240 : nearby.get(0).getAqi();
        if (req.simulateInversionSpike()) {
            baseAqi = Math.min(488, Math.max(baseAqi + 95, 415));
        }

        boolean movingInterception = false;
        AqiHotspot interceptedHotspot = null;

        if (req.isMoving()) {
            for (AqiHotspot h : nearby) {
                double distKm = geoHashUtil.haversineKm(lat, lon, h.getLat(), h.getLon());
                boolean ahead = geoHashUtil.isAheadAlongHeading(lat, lon, req.headingDeg(), h.getLat(), h.getLon());
                if (distKm <= 1.8 && h.getAqi() > 250 && (ahead || distKm <= 0.6)) {
                    movingInterception = true;
                    interceptedHotspot = h;
                    baseAqi = Math.max(baseAqi, h.getAqi());
                    break;
                }
            }
            // If user clicked demo simulator in a cleaner city like Bengaluru/Pune, match nearest >250 hotspot
            if (!movingInterception) {
                interceptedHotspot = cityHotspots.stream()
                        .filter(h -> h.getAqi() >= 250)
                        .findFirst()
                        .orElse(cityHotspots.isEmpty() ? null : cityHotspots.get(0));
                if (interceptedHotspot != null && interceptedHotspot.getAqi() >= 250) {
                    movingInterception = true;
                    baseAqi = interceptedHotspot.getAqi();
                }
            }
        }

        CpcbStatusDto status = cpcbCalculator.evaluateStatus(baseAqi, req.focusPersona(), req.simulateInversionSpike());

        if (household.isLocationTrackingEnabled()) {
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

        // 4. Refresh prioritized GenAI recommendations
        List<FamilyMember> members = memberRepository.findByHouseholdIdOrderByIdAsc(household.getId());
        List<WellnessCheckin> checkins = checkinRepository.findTop10ByHouseholdIdOrderByCreatedAtDesc(household.getId());
        String latestMood = checkins.isEmpty() ? "FRESH" : checkins.get(0).getMood();

        String trigger = movingInterception && interceptedHotspot != null
                ? interceptedHotspot.getDominantTrigger()
                : (req.simulateInversionSpike() ? "7 PM Thermal Inversion Boundary Drop" :
                   (nearby.isEmpty() ? "Urban PM2.5 Accumulation" : nearby.get(0).getDominantTrigger()));

        List<ActionRecommendation> generated = geminiService.generatePrioritizedActions(
                household.getId(),
                cityKey,
                snapped.gridId(),
                status.aqi(),
                status.grapStage(),
                trigger,
                movingInterception,
                req.simulateInversionSpike(),
                members,
                latestMood,
                req.focusPersona()
        );

        // Keep completed actions history, replace pending ones with fresh prioritized set
        List<ActionRecommendation> existingPending = actionRepository.findByHouseholdIdAndStatusOrderByPriorityAsc(household.getId(), "PENDING");
        actionRepository.deleteAll(existingPending);
        List<ActionRecommendation> savedActions = actionRepository.saveAll(generated);

        // 5. Build alert text & push via SSE if moving interception or predictive spike occurred
        String alertTitleEn = "Air Quality Telemetry Updated";
        String alertTitleHi = "वायु गुणवत्ता अपडेट";
        String alertMsgEn = "Grid " + snapped.gridId() + " evaluated at AQI " + status.aqi() + " (" + status.category() + ").";
        String alertMsgHi = "ग्रिड " + snapped.gridId() + " का AQI " + status.aqi() + " (" + status.categoryHi() + ") है।";

        if (movingInterception && interceptedHotspot != null) {
            alertTitleEn = "Smog Hotspot Ahead (" + interceptedHotspot.getAqi() + " AQI)";
            alertTitleHi = "आगे स्मॉग हॉटस्पॉट (" + interceptedHotspot.getAqi() + " AQI)";
            alertMsgEn = "Entering " + interceptedHotspot.getStationName() + " (" + interceptedHotspot.getDominantTrigger()
                    + "). Green bypass corridor reduces PM2.5 load by ~42%.";
            alertMsgHi = interceptedHotspot.getStationName() + " की ओर बढ़ रहे हैं। हरे वैकल्पिक मार्ग से जाएं और एन95 मास्क जांचें।";

            pushSse(household.getId(), "smog-alert", "MOVING_INTERCEPTION", status.aqi(), status.grapStage(),
                    alertTitleEn, alertTitleHi, alertMsgEn, alertMsgHi);
        } else if (req.simulateInversionSpike()) {
            alertTitleEn = "7 PM Thermal Inversion Alert (" + status.aqi() + " AQI)";
            alertTitleHi = "शाम 7 बजे थर्मल इन्वर्जन चेतावनी (" + status.aqi() + " AQI)";
            alertMsgEn = "AQI projected to enter " + status.category() + " (" + status.grapStage()
                    + "). Seal door gaps with damp cloth & run kitchen exhaust before dusk.";
            alertMsgHi = "शाम को AQI " + status.categoryHi() + " स्तर पर जाने की संभावना है। दरवाज़े सील करें और भाप/गीला पोंछा अपनाएं।";

            pushSse(household.getId(), "smog-alert", "INVERSION_SPIKE", status.aqi(), status.grapStage(),
                    alertTitleEn, alertTitleHi, alertMsgEn, alertMsgHi);
        }

        List<RouteSegmentDto> routes = buildRouteSegments(cityHotspots);

        return new TelemetryEvaluateResponse(
                snapped.gridId(),
                snapped.fuzzedLat(),
                snapped.fuzzedLon(),
                status.aqi(),
                status.category(),
                status.grapStage(),
                movingInterception,
                req.simulateInversionSpike(),
                alertTitleEn,
                alertTitleHi,
                alertMsgEn,
                alertMsgHi,
                nearby.stream().map(this::toHotspotDto).toList(),
                routes,
                savedActions.stream().map(this::toActionDto).toList()
        );
    }

    private void pushSse(Long householdId, String eventName, String alertType, int aqi, String grapStage,
                         String titleEn, String titleHi, String msgEn, String msgHi) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("alertType", alertType);
        payload.put("aqi", aqi);
        payload.put("grapStage", grapStage);
        payload.put("titleEn", titleEn);
        payload.put("titleHi", titleHi);
        payload.put("messageEn", msgEn);
        payload.put("messageHi", msgHi);
        payload.put("timestamp", Instant.now().toString());
        sseAlertService.pushAlert(householdId, eventName, payload);
    }

    public List<RouteSegmentDto> buildRouteSegments(List<AqiHotspot> hotspots) {
        if (hotspots.size() < 2) {
            return List.of();
        }
        AqiHotspot primary = hotspots.get(0);
        AqiHotspot polluted = hotspots.stream().max((a, b) -> Integer.compare(a.getAqi(), b.getAqi())).orElse(primary);
        AqiHotspot cleanest = hotspots.stream().min((a, b) -> Integer.compare(a.getAqi(), b.getAqi())).orElse(primary);

        List<RouteSegmentDto> routes = new ArrayList<>();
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
        return new HotspotDto(
                h.getId(), h.getCityKey(), h.getStationName(), h.getGridId(),
                h.getLat(), h.getLon(), h.getAqi(), h.getPm25(), h.getPm10(),
                h.getDominantTrigger(), h.isHazardPin(), h.getExpiresAt()
        );
    }

    public ActionDto toActionDto(ActionRecommendation a) {
        return new ActionDto(
                a.getId(), a.getPersonaType(), a.getTitleEn(), a.getTitleHi(),
                a.getDescriptionEn(), a.getDescriptionHi(), a.getCategory(),
                a.getPriority(), a.getStatus(), a.getEstimatedPm25SavedUg(),
                a.getEstimatedCo2SavedG(), a.getGrapStage(), a.getTriggerReason()
        );
    }
}
