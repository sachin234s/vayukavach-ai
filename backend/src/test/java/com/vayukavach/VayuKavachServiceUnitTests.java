package com.vayukavach;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vayukavach.domain.ActionRecommendation;
import com.vayukavach.domain.FamilyMember;
import com.vayukavach.domain.FilterEquipment;
import com.vayukavach.domain.WellnessCheckin;
import com.vayukavach.dto.DashboardDtos.DailyHistoryPointDto;
import com.vayukavach.dto.DashboardDtos.FutureOutlookDto;
import com.vayukavach.dto.DashboardDtos.LocationSearchResultDto;
import com.vayukavach.dto.DashboardDtos.WeatherDto;
import com.vayukavach.dto.HouseholdDtos.ActionDto;
import com.vayukavach.dto.HouseholdDtos.FilterEquipmentDto;
import com.vayukavach.service.CityCatalog;
import com.vayukavach.service.CpcbAqiCalculator;
import com.vayukavach.service.DtoMapper;
import com.vayukavach.service.GeoHashUtil;
import com.vayukavach.service.IndianSmogRuleEngine;
import com.vayukavach.service.LocationWeatherService;
import com.vayukavach.service.OutlookProjectionService;
import com.vayukavach.service.SseAlertService;
import org.junit.jupiter.api.Test;
import org.springframework.cache.support.NoOpCacheManager;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class VayuKavachServiceUnitTests {

    private final DtoMapper dtoMapper = new DtoMapper();

    @Test
    void dtoMapperClampsFilterRemainingPercentageAndSanitizesHtml() {
        FilterEquipment equipment = new FilterEquipment();
        equipment.setEquipmentType("N95_MASK");
        equipment.setLabel("Kid N95");
        equipment.setTotalCapacityHours(40);
        equipment.setUsedHours(50.0);

        FilterEquipmentDto dto = dtoMapper.toFilterDto(equipment);
        assertThat(dto.remainingPercent()).isZero();
        assertThat(dto.usedHours()).isEqualTo(50.0);

        String clean = dtoMapper.sanitizePlainText(" <script>alert(1)</script>\nClean\tName ");
        assertThat(clean).doesNotContain("<", ">", "\n", "\t");
    }

    @Test
    void cityCatalogResolvesKnownAndUnknownCitiesCleanly() {
        assertThat(CityCatalog.displayName("DELHI")).isEqualTo("Delhi (Anand Vihar)");
        assertThat(CityCatalog.displayName("BENGALURU")).isEqualTo("Bengaluru (Silk Board)");
        assertThat(CityCatalog.displayName("JAIPUR")).isEqualTo("JAIPUR");
        assertThat(CityCatalog.PRESETS).hasSize(5);
    }

    @Test
    void smogRuleEngineAdaptsToMovingInterceptionAndBreathlessness() {
        IndianSmogRuleEngine engine = new IndianSmogRuleEngine();
        FamilyMember senior = new FamilyMember();
        senior.setPersonaType("SENIOR");

        List<ActionRecommendation> remedies = engine.generateRemedies(
                1L, 420, "STAGE_III", "Open Biomass Smoke",
                true, true, "BREATHLESS", List.of(senior));

        assertThat(remedies).hasSize(3);
        assertThat(remedies.get(0).getCategory()).isEqualTo("REROUTE_MASK");
        assertThat(remedies.stream().map(ActionRecommendation::getCategory))
                .contains("INDOOR_SHIELD", "HOUSEHOLD_HYGIENE");
    }

    @Test
    void locationWeatherAndOutlookServicesInferCitiesAndBuildProjections() {
        LocationWeatherService weatherService = new LocationWeatherService(
                new ObjectMapper(), new NoOpCacheManager(), new GeoHashUtil());
        OutlookProjectionService outlookService = new OutlookProjectionService(new CpcbAqiCalculator());

        assertThat(weatherService.inferNearestCityKey(12.97, 77.64)).isEqualTo("BENGALURU");
        assertThat(weatherService.inferNearestCityKey(19.07, 72.87)).isEqualTo("MUMBAI");

        List<LocationSearchResultDto> matches = weatherService.searchLocations("Indiranagar");
        assertThat(matches).isNotEmpty();
        assertThat(matches.get(0).cityKey()).isEqualTo("BENGALURU");

        WeatherDto weather = new WeatherDto(18.0, 17.5, 66, 4.5, "NW", "Smog", "स्मॉग",
                "haze", "HIGH", 1.5, "06:51 AM", "05:27 PM", "INDIAN_SEASONAL_SIMULATOR");
        FamilyMember senior = new FamilyMember();
        senior.setPersonaType("SENIOR");

        List<DailyHistoryPointDto> history = outlookService.build7DayHistory(
                386, weather, 140.0, List.<WellnessCheckin>of());
        List<FutureOutlookDto> outlook = outlookService.build3DayFutureOutlook(
                386, weather, List.of(senior));

        assertThat(history).hasSize(7);
        assertThat(history.get(6).dayName()).isEqualTo("Today");
        assertThat(outlook).hasSize(3);
        assertThat(outlook.get(0).recommendationEn()).contains("Keep Seniors indoors");
    }

    @Test
    void sseAlertServiceSubscribesAndBroadcastsWithoutThrowingOnDisconnectedEmitters() {
        SseAlertService sse = new SseAlertService();
        SseEmitter emitter = sse.subscribe(99L);
        assertThat(emitter).isNotNull();

        sse.pushAlert(99L, "smog-alert", Map.of("aqi", 390, "grapStage", "STAGE_II"));
        sse.sendHeartbeats();
        emitter.complete();
    }

    @Test
    void actionDtoMapperPreservesFields() {
        ActionRecommendation action = new ActionRecommendation();
        action.setPersonaType("KID");
        action.setTitleEn("Wet mop");
        action.setTitleHi("गीला पोंछा");
        action.setDescriptionEn("Avoid dry sweeping");
        action.setDescriptionHi("झाड़ू न लगाएं");
        action.setCategory("HOUSEHOLD_HYGIENE");
        action.setPriority(2);
        action.setStatus("PENDING");
        action.setEstimatedPm25SavedUg(34.0);
        action.setEstimatedCo2SavedG(0.0);
        action.setGrapStage("STAGE_II");
        action.setTriggerReason("Dust");

        ActionDto dto = dtoMapper.toActionDto(action);
        assertThat(dto.personaType()).isEqualTo("KID");
        assertThat(dto.estimatedPm25SavedUg()).isEqualTo(34.0);
    }
}
