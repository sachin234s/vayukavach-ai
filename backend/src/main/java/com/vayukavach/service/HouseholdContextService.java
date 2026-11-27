package com.vayukavach.service;

import com.vayukavach.config.JwtAuthenticationFilter.AuthenticatedPrincipal;
import com.vayukavach.domain.ActionRecommendation;
import com.vayukavach.domain.FamilyMember;
import com.vayukavach.domain.FilterEquipment;
import com.vayukavach.domain.Household;
import com.vayukavach.domain.TelemetryLog;
import com.vayukavach.domain.WellnessCheckin;
import com.vayukavach.repository.ActionRecommendationRepository;
import com.vayukavach.repository.FamilyMemberRepository;
import com.vayukavach.repository.FilterEquipmentRepository;
import com.vayukavach.repository.HouseholdRepository;
import com.vayukavach.repository.TelemetryLogRepository;
import com.vayukavach.repository.UserAccountRepository;
import com.vayukavach.repository.WellnessCheckinRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Resolves the active authenticated or zero-login demo household and seeds realistic initial fixtures.
 */
@Service
public class HouseholdContextService implements CommandLineRunner {

    public static final String DEMO_HOUSEHOLD_CODE = "SHARMA_DEMO";
    public static final String DEMO_USER_EMAIL = "sharma.demo@vayukavach.in";
    private static final String DEMO_PASSWORD_SEED = "SharmaDemo@2026";

    private final HouseholdRepository householdRepository;
    private final UserAccountRepository userAccountRepository;
    private final FamilyMemberRepository familyMemberRepository;
    private final ActionRecommendationRepository actionRepository;
    private final FilterEquipmentRepository filterRepository;
    private final WellnessCheckinRepository checkinRepository;
    private final TelemetryLogRepository telemetryLogRepository;
    private final PasswordEncoder passwordEncoder;

    public HouseholdContextService(
            HouseholdRepository householdRepository,
            UserAccountRepository userAccountRepository,
            FamilyMemberRepository familyMemberRepository,
            ActionRecommendationRepository actionRepository,
            FilterEquipmentRepository filterRepository,
            WellnessCheckinRepository checkinRepository,
            TelemetryLogRepository telemetryLogRepository,
            PasswordEncoder passwordEncoder) {
        this.householdRepository = householdRepository;
        this.userAccountRepository = userAccountRepository;
        this.familyMemberRepository = familyMemberRepository;
        this.actionRepository = actionRepository;
        this.filterRepository = filterRepository;
        this.checkinRepository = checkinRepository;
        this.telemetryLogRepository = telemetryLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        userAccountRepository.findByEmail(DEMO_USER_EMAIL).ifPresent(user -> {
            if (!passwordEncoder.matches(DEMO_PASSWORD_SEED, user.getPasswordHash())) {
                user.setPasswordHash(passwordEncoder.encode(DEMO_PASSWORD_SEED));
                userAccountRepository.save(user);
            }
        });
        householdRepository.findByHouseholdCode(DEMO_HOUSEHOLD_CODE).ifPresent(h -> {
            List<FamilyMember> members = familyMemberRepository.findByHouseholdIdOrderByIdAsc(h.getId());
            for (FamilyMember m : members) {
                String plain = m.getHealthConditions();
                m.setHealthConditions(null);
                familyMemberRepository.saveAndFlush(m);
                m.setHealthConditions(plain);
                familyMemberRepository.save(m);
            }
        });
    }

    /**
     * Prevents privilege confusion: an authenticated JWT whose household was forgotten/deleted
     * will never silently fall back to the shared demo household.
     */
    public Household resolveCurrentHousehold() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedPrincipal principal) {
            return householdRepository.findById(principal.householdId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.UNAUTHORIZED,
                            "Household session has been deleted or expired. Please sign in again."
                    ));
        }
        return getOrCreateDemoHousehold();
    }

    /**
     * Returns true when the caller is browsing without a JWT bearer session.
     */
    public boolean isDemoSession() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null || !(auth.getPrincipal() instanceof AuthenticatedPrincipal);
    }

    /**
     * Returns the demo household, creating seeded multi-generational records if absent.
     */
    @Transactional
    public Household getOrCreateDemoHousehold() {
        return householdRepository.findByHouseholdCode(DEMO_HOUSEHOLD_CODE)
                .orElseGet(this::createFreshDemoHousehold);
    }

    /**
     * Seeds a fresh zero-login demo household with three generations, starter actions, filters, check-in, and grid log.
     */
    @Transactional
    public Household createFreshDemoHousehold() {
        Household h = new Household();
        h.setHouseholdCode(DEMO_HOUSEHOLD_CODE);
        h.setFamilyName("Sharma Family (Demo)");
        h.setCityKey("DELHI");
        h.setHomeGridId("DEL_2865_7731");
        h.setLocationTrackingEnabled(true);
        h.setPm25SavedTotalUg(142.5);
        h.setCo2SavedTotalG(1850.0);
        h = householdRepository.save(h);

        FamilyMember senior = saveMember(h.getId(), "SENIOR", "Member_A: Senior_72_Asthma", "Dada Ji (72)", 72,
                "Mild Bronchial Asthma & Hypertension", 1.45,
                "{\"seniorMode\":true,\"lang\":\"hi\",\"activeTab\":\"live\",\"commuteKm\":2,\"compactMap\":false}");
        FamilyMember adult = saveMember(h.getId(), "ADULT", "Member_B: Adult_38_Commuter", "Priya (38)", 38,
                "Allergic Rhinitis during peak winter smog", 1.15,
                "{\"seniorMode\":false,\"lang\":\"en\",\"activeTab\":\"live\",\"commuteKm\":14,\"compactMap\":false}");
        FamilyMember kid = saveMember(h.getId(), "KID", "Member_C: Kid_9_School", "Aarav (9)", 9,
                "Developing Lungs - Morning School Bus", 1.35,
                "{\"seniorMode\":false,\"lang\":\"en\",\"activeTab\":\"live\",\"commuteKm\":5,\"compactMap\":false}");

        seedDemoActions(h.getId(), senior.getId(), adult.getId(), kid.getId());
        seedDemoFilters(h.getId());
        seedInitialCheckinAndTelemetry(h.getId(), senior.getId());
        return h;
    }

    private FamilyMember saveMember(
            Long householdId, String persona, String code, String name, int age,
            String conditions, double sensitivity, String uiJson) {
        FamilyMember member = new FamilyMember();
        member.setHouseholdId(householdId);
        member.setPersonaType(persona);
        member.setAnonymizedCode(code);
        member.setDisplayName(name);
        member.setAge(age);
        member.setHealthConditions(conditions);
        member.setSensitivityMultiplier(sensitivity);
        member.setUiPreferencesJson(uiJson);
        return familyMemberRepository.save(member);
    }

    private void seedDemoActions(Long householdId, Long seniorId, Long adultId, Long kidId) {
        actionRepository.saveAll(List.of(
                buildAction(householdId, seniorId, "SENIOR",
                        "Damp Cloth Draft-Stopper + Indoor Rest",
                        "दरवाज़ों के नीचे गीला कपड़ा लगाएं और अंदर रहें",
                        "Place damp folded cloth along main door gaps and keep Dada Ji indoors; avoid morning walk before 11:30 AM.",
                        "मुख्य दरवाज़े के नीचे गीला कपड़ा रखें और दादा जी को सुबह 11:30 बजे से पहले बाहर न टहलने दें।",
                        "INDOOR_SHIELD", 1, 42.0, 0.0, "Morning Thermal Inversion (AQI 386)"),
                buildAction(householdId, adultId, "ADULT",
                        "Switch Scooter Commute to AC Metro + N95 Fit",
                        "दोपहिया की जगह एसी मेट्रो और एन95 मास्क चुनें",
                        "Swap two-wheeler trip near Anand Vihar bottleneck for AC Metro; perform 2-finger nose-bridge seal check on N95.",
                        "आनंद विहार जाम से बचने के लिए एसी मेट्रो लें और एन95 मास्क की नोज़-क्लिप ठीक से दबाकर जांचें।",
                        "COMMUTE_SWITCH", 2, 68.5, 1420.0, "Traffic Bottleneck NO2 + PM2.5 Spike"),
                buildAction(householdId, kidId, "KID",
                        "Wet-Mop Floors + Exhaust During Tadka",
                        "झाड़ू के बजाय गीला पोंछा और तड़के के समय एग्जॉस्ट चलाएं",
                        "Use wet mopping instead of dry broom sweeping to prevent dust resuspension; keep kitchen exhaust ON during tadka.",
                        "सूखी झाड़ू से धूल उड़ती है—गीला पोंछा लगाएं और तड़के के बाद 10 मिनट तक एग्जॉस्ट फैन चलाए रखें।",
                        "HOUSEHOLD_HYGIENE", 3, 31.0, 0.0, "Indoor PM2.5 Resuspension Control")
        ));
    }

    private ActionRecommendation buildAction(
            Long householdId, Long memberId, String persona, String titleEn, String titleHi,
            String descEn, String descHi, String category, int priority,
            double pm25Saved, double co2Saved, String triggerReason) {
        ActionRecommendation rec = new ActionRecommendation();
        rec.setHouseholdId(householdId);
        rec.setMemberId(memberId);
        rec.setPersonaType(persona);
        rec.setTitleEn(titleEn);
        rec.setTitleHi(titleHi);
        rec.setDescriptionEn(descEn);
        rec.setDescriptionHi(descHi);
        rec.setCategory(category);
        rec.setPriority(priority);
        rec.setEstimatedPm25SavedUg(pm25Saved);
        rec.setEstimatedCo2SavedG(co2Saved);
        rec.setGrapStage("STAGE_II");
        rec.setTriggerReason(triggerReason);
        return rec;
    }

    private void seedDemoFilters(Long householdId) {
        FilterEquipment mask = new FilterEquipment();
        mask.setHouseholdId(householdId);
        mask.setEquipmentType("N95_MASK");
        mask.setLabel("Priya & Aarav N95/N99 Masks");
        mask.setTotalCapacityHours(40);
        mask.setUsedHours(26.5);

        FilterEquipment hepa = new FilterEquipment();
        hepa.setHouseholdId(householdId);
        hepa.setEquipmentType("HEPA_PURIFIER");
        hepa.setLabel("Living Room HEPA-13 Filter");
        hepa.setTotalCapacityHours(1800);
        hepa.setUsedHours(1140.0);

        filterRepository.saveAll(List.of(mask, hepa));
    }

    private void seedInitialCheckinAndTelemetry(Long householdId, Long seniorId) {
        WellnessCheckin checkin = new WellnessCheckin();
        checkin.setHouseholdId(householdId);
        checkin.setMemberId(seniorId);
        checkin.setMood("MILD_IRRITATION");
        checkin.setNotes("Slight throat scratchiness around 7:30 AM");
        checkin.setAqiAtCheckin(386);
        checkinRepository.save(checkin);

        TelemetryLog logEntry = new TelemetryLog();
        logEntry.setHouseholdId(householdId);
        logEntry.setGridId("DEL_2865_7731");
        logEntry.setFuzzedLat(28.647);
        logEntry.setFuzzedLon(77.316);
        logEntry.setCityKey("DELHI");
        logEntry.setAqi(386);
        logEntry.setPm25(231.8);
        logEntry.setGrapStage("STAGE_II");
        telemetryLogRepository.save(logEntry);
    }
}
