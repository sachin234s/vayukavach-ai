package com.vayukavach.service;

import com.vayukavach.domain.ActionRecommendation;
import com.vayukavach.domain.FamilyMember;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 100% deterministic offline/keyless fallback engine for Indian urban smog remedies.
 * Ensures the app never shows blank cards or fails when GEMINI_API_KEY is omitted.
 */
@Service
public class IndianSmogRuleEngine {

    public List<ActionRecommendation> generateRemedies(
            Long householdId,
            int aqi,
            String grapStage,
            String trigger,
            boolean isMoving,
            boolean inversionSpike,
            String latestMood,
            List<FamilyMember> members) {

        List<ActionRecommendation> list = new ArrayList<>();
        boolean breathless = "BREATHLESS".equalsIgnoreCase(latestMood) || "MILD_IRRITATION".equalsIgnoreCase(latestMood);

        Long seniorId = findMemberIdByPersona(members, "SENIOR");
        Long adultId = findMemberIdByPersona(members, "ADULT");
        Long kidId = findMemberIdByPersona(members, "KID");

        if (isMoving) {
            list.add(build(
                    householdId, adultId, "ADULT",
                    "Reroute via Green Corridor + N95 Fit Check",
                    "हरे गलियारे से जाएं और एन95 मास्क की जांच करें",
                    "Hotspot >" + aqi + " AQI detected ahead (" + trigger + "). Take the buffered green bypass and pinch N95 nose wire.",
                    "आगे " + aqi + " AQI का स्मॉग ज़ोन है। वैकल्पिक हरे मार्ग से जाएं और एन95 मास्क की नोज़-क्लिप दबाएं।",
                    "REROUTE_MASK", 1, 58.0, 620.0, grapStage, trigger
            ));
        }

        if (inversionSpike || aqi >= 250 || breathless) {
            list.add(build(
                    householdId, seniorId, "SENIOR",
                    "Damp Cloth Draft-Stopper + Warm Saline/Steam",
                    "दरवाज़ों पर गीला कपड़ा लगाएं और भाप/गुनगुने पानी से गरारे",
                    "Seal balcony & door gaps with damp folded cloth before 7 PM inversion; do 5-min plain steam inhalation for throat relief.",
                    "शाम 7 बजे से पहले दरवाज़ों के नीचे गीला कपड़ा रखें; गले की राहत के लिए 5 मिनट सादी भाप लें।",
                    "INDOOR_SHIELD", list.size() + 1, 46.0, 0.0, grapStage,
                    breathless ? "Adapted to recent symptom check-in (" + latestMood + ")" : trigger
            ));
        }

        list.add(build(
                householdId, kidId, "KID",
                "Wet-Mop Floors + Exhaust During Tadka",
                "गीला पोंछा लगाएं और तड़के में किचन एग्जॉस्ट चलाएं",
                "Avoid dry jhadu sweeping; wet-mop rooms and keep kitchen chimney/exhaust running 10 mins after tadka.",
                "सूखी झाड़ू न लगाएं—गीला पोंछा करें और तड़के के बाद 10 मिनट तक एग्जॉस्ट फैन चलाए रखें।",
                "HOUSEHOLD_HYGIENE", list.size() + 1, 34.0, 0.0, grapStage, trigger
        ));

        if (list.size() < 3) {
            list.add(build(
                    householdId, adultId, "ADULT",
                    "Switch Two-Wheeler/Auto to AC Metro",
                    "दोपहिया के बजाय एसी मेट्रो से यात्रा करें",
                    "Cutting one open-air commute saves ~68 µg PM2.5 lung load and avoids peak traffic idling.",
                    "दोपहिया की जगह एसी मेट्रो चुनने से लगभग 68 µg PM2.5 और ट्रैफिक धुएं से बचाव होता है।",
                    "COMMUTE_SWITCH", list.size() + 1, 68.5, 1420.0, grapStage, "Commute Exposure & CO2 Reduction"
            ));
        }

        return list.subList(0, Math.min(3, list.size()));
    }

    private Long findMemberIdByPersona(List<FamilyMember> members, String personaType) {
        return members.stream()
                .filter(m -> personaType.equals(m.getPersonaType()))
                .map(FamilyMember::getId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private ActionRecommendation build(
            Long householdId, Long memberId, String persona,
            String titleEn, String titleHi, String descEn, String descHi,
            String category, int priority, double pm25Saved, double co2Saved,
            String grapStage, String triggerReason) {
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
        rec.setStatus("PENDING");
        rec.setEstimatedPm25SavedUg(pm25Saved);
        rec.setEstimatedCo2SavedG(co2Saved);
        rec.setGrapStage(grapStage);
        rec.setTriggerReason(triggerReason);
        return rec;
    }
}
