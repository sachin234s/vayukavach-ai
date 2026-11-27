package com.vayukavach;

import com.vayukavach.dto.HouseholdDtos.ActionCompletionResponse;
import com.vayukavach.dto.HouseholdDtos.CreateMemberRequest;
import com.vayukavach.dto.HouseholdDtos.FamilyMemberDto;
import com.vayukavach.dto.HouseholdDtos.FilterEquipmentDto;
import com.vayukavach.dto.HouseholdDtos.FilterLogRequest;
import com.vayukavach.dto.HouseholdDtos.MemberUiPreferencesDto;
import com.vayukavach.dto.HouseholdDtos.WellnessCheckinDto;
import com.vayukavach.dto.HouseholdDtos.WellnessCheckinRequest;
import com.vayukavach.dto.TelemetryDtos.HazardPinRequest;
import com.vayukavach.dto.TelemetryDtos.HotspotDto;
import com.vayukavach.dto.TelemetryDtos.TelemetryEvaluateRequest;
import com.vayukavach.dto.TelemetryDtos.TelemetryEvaluateResponse;
import com.vayukavach.service.DashboardService;
import com.vayukavach.service.FamilyMemberService;
import com.vayukavach.service.HouseholdActionService;
import com.vayukavach.service.HouseholdContextService;
import com.vayukavach.service.PrivacyVaultService;
import com.vayukavach.service.TelemetryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class VayuKavachCoreWorkflowTests {

    @Autowired
    private FamilyMemberService familyMemberService;

    @Autowired
    private HouseholdActionService actionService;

    @Autowired
    private PrivacyVaultService privacyVaultService;

    @Autowired
    private TelemetryService telemetryService;

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private HouseholdContextService contextService;

    @Test
    void familyMemberServiceEnforcesMinimumHouseholdSizeAndPersistsLayout() {
        MemberUiPreferencesDto prefs = new MemberUiPreferencesDto(true, "kn", "history", 6, true, "BENGALURU");
        FamilyMemberDto created = familyMemberService.createFamilyMember(
                new CreateMemberRequest("Grandpa Rao", 74, "SENIOR", "Asthma", prefs));
        assertThat(created.displayName()).isEqualTo("Grandpa Rao (74)");
        assertThat(created.uiPreferences().lang()).isEqualTo("kn");

        familyMemberService.deleteFamilyMember(created.id());
        var remaining = familyMemberService.getFamilyMembers();
        assertThat(remaining).isNotEmpty();

        for (int i = 0; i < remaining.size() - 1; i++) {
            familyMemberService.deleteFamilyMember(remaining.get(i).id());
        }
        Long lastId = remaining.get(remaining.size() - 1).id();
        assertThatThrownBy(() -> familyMemberService.deleteFamilyMember(lastId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one family member");
    }

    @Test
    void householdActionServiceUpdatesFiltersWellnessAndPinsSafely() {
        var dash = dashboardService.getDashboard("DELHI", "ALL", false, null, null, null);
        Long actionId = dash.actions().get(0).id();
        ActionCompletionResponse done = actionService.updateActionStatus(actionId, "COMPLETED");
        assertThat(done.action().status()).isEqualTo("COMPLETED");
        assertThat(done.pm25SavedTotalUg()).isGreaterThan(0.0);

        WellnessCheckinDto checkin = actionService.recordCheckin(
                new WellnessCheckinRequest(null, "BREATHLESS", "<script>cough</script>", 412));
        assertThat(checkin.mood()).isEqualTo("BREATHLESS");
        assertThat(checkin.notes()).doesNotContain("<", ">");

        Long filterId = dash.filters().get(0).id();
        FilterEquipmentDto reset = actionService.updateFilterLog(new FilterLogRequest(filterId, 0, true));
        assertThat(reset.remainingPercent()).isEqualTo(100.0);

        HotspotDto pin = actionService.createCommunityHazardPin(
                new HazardPinRequest("BENGALURU", 12.9784, 77.6408, "<b>Trash Fire</b>", "<b>Park</b>"));
        assertThat(pin.isHazardPin()).isTrue();
        assertThat(pin.stationName()).doesNotContain("<", ">");
    }

    @Test
    void telemetryServiceEvaluatesInversionAndPrivacyVaultExportsAndPausesTracking() {
        var household = contextService.resolveCurrentHousehold();
        TelemetryEvaluateResponse eval = telemetryService.evaluate(
                household,
                new TelemetryEvaluateRequest("DELHI", 28.645, 77.317, false, 0.0, 0.0, true, "SENIOR"));
        assertThat(eval.predictiveSpikeTriggered()).isTrue();
        assertThat(eval.aqi()).isGreaterThanOrEqualTo(415);
        assertThat(eval.suggestedRoutes()).hasSize(2);

        privacyVaultService.updatePrivacySettings(false);
        Map<String, Object> export = privacyVaultService.exportHouseholdData();
        assertThat(export).containsKeys("dpdpNotice", "household", "members", "actions");
    }
}
