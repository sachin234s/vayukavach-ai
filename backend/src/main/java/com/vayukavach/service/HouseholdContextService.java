package com.vayukavach.service;

import com.vayukavach.config.JwtAuthenticationFilter.AuthenticatedPrincipal;
import com.vayukavach.domain.*;
import com.vayukavach.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class HouseholdContextService implements CommandLineRunner {

    public static final String DEMO_HOUSEHOLD_CODE = "SHARMA_DEMO";
    public static final String DEMO_USER_EMAIL = "sharma.demo@vayukavach.in";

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
            if (!passwordEncoder.matches("SharmaDemo@2026", user.getPasswordHash())) {
                user.setPasswordHash(passwordEncoder.encode("SharmaDemo@2026"));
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
     * will NEVER silently fall back to the shared demo household.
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

    public boolean isDemoSession() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null || !(auth.getPrincipal() instanceof AuthenticatedPrincipal);
    }

    @Transactional
    public Household getOrCreateDemoHousehold() {
        return householdRepository.findByHouseholdCode(DEMO_HOUSEHOLD_CODE)
                .orElseGet(this::createFreshDemoHousehold);
    }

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

        FamilyMember senior = new FamilyMember();
        senior.setHouseholdId(h.getId());
        senior.setPersonaType("SENIOR");
        senior.setAnonymizedCode("Member_A: Senior_72_Asthma");
        senior.setDisplayName("Dada Ji (72)");
        senior.setAge(72);
        senior.setHealthConditions("Mild Bronchial Asthma & Hypertension");
        senior.setSensitivityMultiplier(1.45);
        senior.setUiPreferencesJson("{\"seniorMode\":true,\"lang\":\"hi\",\"activeTab\":\"live\",\"commuteKm\":2,\"compactMap\":false}");
        senior = familyMemberRepository.save(senior);

        FamilyMember adult = new FamilyMember();
        adult.setHouseholdId(h.getId());
        adult.setPersonaType("ADULT");
        adult.setAnonymizedCode("Member_B: Adult_38_Commuter");
        adult.setDisplayName("Priya (38)");
        adult.setAge(38);
        adult.setHealthConditions("Allergic Rhinitis during peak winter smog");
        adult.setSensitivityMultiplier(1.15);
        adult.setUiPreferencesJson("{\"seniorMode\":false,\"lang\":\"en\",\"activeTab\":\"live\",\"commuteKm\":14,\"compactMap\":false}");
        adult = familyMemberRepository.save(adult);

        FamilyMember kid = new FamilyMember();
        kid.setHouseholdId(h.getId());
        kid.setPersonaType("KID");
        kid.setAnonymizedCode("Member_C: Kid_9_School");
        kid.setDisplayName("Aarav (9)");
        kid.setAge(9);
        kid.setHealthConditions("Developing Lungs - Morning School Bus");
        kid.setSensitivityMultiplier(1.35);
        kid.setUiPreferencesJson("{\"seniorMode\":false,\"lang\":\"en\",\"activeTab\":\"live\",\"commuteKm\":5,\"compactMap\":false}");
        kid = familyMemberRepository.save(kid);

        ActionRecommendation a1 = new ActionRecommendation();
        a1.setHouseholdId(h.getId());
        a1.setMemberId(senior.getId());
        a1.setPersonaType("SENIOR");
        a1.setTitleEn("Damp Cloth Draft-Stopper + Indoor Rest");
        a1.setTitleHi("दरवाज़ों के नीचे गीला कपड़ा लगाएं और अंदर रहें");
        a1.setDescriptionEn("Place damp folded cloth along main door gaps and keep Dada Ji indoors; avoid morning walk before 11:30 AM.");
        a1.setDescriptionHi("मुख्य दरवाज़े के नीचे गीला कपड़ा रखें और दादा जी को सुबह 11:30 बजे से पहले बाहर न टहलने दें।");
        a1.setCategory("INDOOR_SHIELD");
        a1.setPriority(1);
        a1.setEstimatedPm25SavedUg(42.0);
        a1.setEstimatedCo2SavedG(0.0);
        a1.setGrapStage("STAGE_III");
        a1.setTriggerReason("Morning Thermal Inversion (AQI 386)");
        actionRepository.save(a1);

        ActionRecommendation a2 = new ActionRecommendation();
        a2.setHouseholdId(h.getId());
        a2.setMemberId(adult.getId());
        a2.setPersonaType("ADULT");
        a2.setTitleEn("Switch Scooter Commute to AC Metro + N95 Fit");
        a2.setTitleHi("दोपहिया की जगह एसी मेट्रो और एन95 मास्क चुनें");
        a2.setDescriptionEn("Swap two-wheeler trip near Anand Vihar bottleneck for AC Metro; perform 2-finger nose-bridge seal check on N95.");
        a2.setDescriptionHi("आनंद विहार जाम से बचने के लिए एसी मेट्रो लें और एन95 मास्क की नोज़-क्लिप ठीक से दबाकर जांचें।");
        a2.setCategory("COMMUTE_SWITCH");
        a2.setPriority(2);
        a2.setEstimatedPm25SavedUg(68.5);
        a2.setEstimatedCo2SavedG(1420.0);
        a2.setGrapStage("STAGE_III");
        a2.setTriggerReason("Traffic Bottleneck NO2 + PM2.5 Spike");
        actionRepository.save(a2);

        ActionRecommendation a3 = new ActionRecommendation();
        a3.setHouseholdId(h.getId());
        a3.setMemberId(kid.getId());
        a3.setPersonaType("KID");
        a3.setTitleEn("Wet-Mop Floors + Exhaust During Tadka");
        a3.setTitleHi("झाड़ू के बजाय गीला पोंछा और तड़के के समय एग्जॉस्ट चलाएं");
        a3.setDescriptionEn("Use wet mopping instead of dry broom sweeping to prevent dust resuspension; keep kitchen exhaust ON during tadka.");
        a3.setDescriptionHi("सूखी झाड़ू से धूल उड़ती है—गीला पोंछा लगाएं और तड़के के बाद 10 मिनट तक एग्जॉस्ट फैन चलाए रखें।");
        a3.setCategory("HOUSEHOLD_HYGIENE");
        a3.setPriority(3);
        a3.setEstimatedPm25SavedUg(31.0);
        a3.setEstimatedCo2SavedG(0.0);
        a3.setGrapStage("STAGE_III");
        a3.setTriggerReason("Indoor PM2.5 Resuspension Control");
        actionRepository.save(a3);

        FilterEquipment f1 = new FilterEquipment();
        f1.setHouseholdId(h.getId());
        f1.setEquipmentType("N95_MASK");
        f1.setLabel("Priya & Aarav N95/N99 Masks");
        f1.setTotalCapacityHours(40);
        f1.setUsedHours(26.5);
        filterRepository.save(f1);

        FilterEquipment f2 = new FilterEquipment();
        f2.setHouseholdId(h.getId());
        f2.setEquipmentType("HEPA_PURIFIER");
        f2.setLabel("Living Room HEPA-13 Filter");
        f2.setTotalCapacityHours(1800);
        f2.setUsedHours(1140.0);
        filterRepository.save(f2);

        WellnessCheckin w = new WellnessCheckin();
        w.setHouseholdId(h.getId());
        w.setMemberId(senior.getId());
        w.setMood("MILD_IRRITATION");
        w.setNotes("Slight throat scratchiness around 7:30 AM");
        w.setAqiAtCheckin(386);
        checkinRepository.save(w);

        TelemetryLog t = new TelemetryLog();
        t.setHouseholdId(h.getId());
        t.setGridId("DEL_2865_7731");
        t.setFuzzedLat(28.647);
        t.setFuzzedLon(77.316);
        t.setCityKey("DELHI");
        t.setAqi(386);
        t.setPm25(224.0);
        t.setGrapStage("STAGE_III");
        telemetryLogRepository.save(t);

        return h;
    }
}
