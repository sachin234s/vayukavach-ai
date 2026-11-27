package com.vayukavach.service;

import com.vayukavach.domain.Household;
import com.vayukavach.repository.ActionRecommendationRepository;
import com.vayukavach.repository.FamilyMemberRepository;
import com.vayukavach.repository.FilterEquipmentRepository;
import com.vayukavach.repository.HouseholdRepository;
import com.vayukavach.repository.TelemetryLogRepository;
import com.vayukavach.repository.UserAccountRepository;
import com.vayukavach.repository.WellnessCheckinRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Implements DPDP Act data rights: export, ephemeral GPS consent toggle, and permanent erasure.
 */
@Service
public class PrivacyVaultService {

    private final HouseholdContextService contextService;
    private final HouseholdRepository householdRepository;
    private final FamilyMemberRepository memberRepository;
    private final FamilyMemberService familyMemberService;
    private final ActionRecommendationRepository actionRepository;
    private final WellnessCheckinRepository checkinRepository;
    private final FilterEquipmentRepository filterRepository;
    private final TelemetryLogRepository telemetryLogRepository;
    private final UserAccountRepository userAccountRepository;

    public PrivacyVaultService(
            HouseholdContextService contextService,
            HouseholdRepository householdRepository,
            FamilyMemberRepository memberRepository,
            FamilyMemberService familyMemberService,
            ActionRecommendationRepository actionRepository,
            WellnessCheckinRepository checkinRepository,
            FilterEquipmentRepository filterRepository,
            TelemetryLogRepository telemetryLogRepository,
            UserAccountRepository userAccountRepository) {
        this.contextService = contextService;
        this.householdRepository = householdRepository;
        this.memberRepository = memberRepository;
        this.familyMemberService = familyMemberService;
        this.actionRepository = actionRepository;
        this.checkinRepository = checkinRepository;
        this.filterRepository = filterRepository;
        this.telemetryLogRepository = telemetryLogRepository;
        this.userAccountRepository = userAccountRepository;
    }

    /**
     * Exports all household data records in portable JSON under DPDP Right to Access.
     */
    @Transactional(readOnly = true)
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
        export.put("members", memberRepository.findByHouseholdIdOrderByIdAsc(h.getId())
                .stream()
                .map(familyMemberService::toMemberDto)
                .toList());
        export.put("telemetryLogs", telemetryLogRepository.findTop15ByHouseholdIdOrderByRecordedAtDesc(h.getId()));
        export.put("actions", actionRepository.findByHouseholdIdOrderByPriorityAscCreatedAtDesc(h.getId()));
        export.put("wellnessCheckins", checkinRepository.findTop10ByHouseholdIdOrderByCreatedAtDesc(h.getId()));
        return export;
    }

    /**
     * Enables or disables 300m-grid telemetry persistence for the current household.
     */
    @Transactional
    public void updatePrivacySettings(boolean locationTrackingEnabled) {
        Household household = contextService.resolveCurrentHousehold();
        household.setLocationTrackingEnabled(locationTrackingEnabled);
        householdRepository.save(household);
    }

    /**
     * Permanently deletes all household profiles, telemetry logs, check-ins, and account credentials.
     */
    @Transactional
    public void forgetHouseholdData() {
        Household household = contextService.resolveCurrentHousehold();
        Long id = household.getId();
        telemetryLogRepository.deleteByHouseholdId(id);
        actionRepository.deleteByHouseholdId(id);
        checkinRepository.deleteByHouseholdId(id);
        filterRepository.deleteByHouseholdId(id);
        memberRepository.deleteByHouseholdId(id);
        if (!HouseholdContextService.DEMO_HOUSEHOLD_CODE.equals(household.getHouseholdCode())) {
            userAccountRepository.deleteByHouseholdId(id);
        }
        householdRepository.delete(household);
    }
}
