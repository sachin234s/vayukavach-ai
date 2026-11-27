package com.vayukavach.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vayukavach.domain.ActionRecommendation;
import com.vayukavach.domain.FamilyMember;
import com.vayukavach.security.PromptSanitizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Gemini GenAI Structured JSON Client with mandatory DPDP PromptSanitizer
 * and automatic failover to deterministic IndianSmogRuleEngine when keyless/offline.
 */
@Service
public class GeminiGenAiService {

    private static final Logger log = LoggerFactory.getLogger(GeminiGenAiService.class);

    private final String apiKey;
    private final String model;
    private final PromptSanitizer promptSanitizer;
    private final IndianSmogRuleEngine ruleEngine;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public GeminiGenAiService(
            @Value("${app.genai.gemini-api-key:}") String apiKey,
            @Value("${app.genai.gemini-model:gemini-2.5-flash}") String model,
            PromptSanitizer promptSanitizer,
            IndianSmogRuleEngine ruleEngine,
            ObjectMapper objectMapper) {
        this.apiKey = resolveApiKey(apiKey);
        this.model = model != null && !model.isBlank() ? model.trim() : "gemini-2.5-flash";
        this.promptSanitizer = promptSanitizer;
        this.ruleEngine = ruleEngine;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com")
                .build();
        log.info("VayuKavach AI Engine initialized: {} (model={})",
                isLiveGeminiEnabled() ? "GEMINI_LIVE" : "SMART_RULE_SIMULATOR", this.model);
    }

    private static String resolveApiKey(String configured) {
        String candidate = configured;
        if (candidate == null || candidate.isBlank()) {
            candidate = System.getenv("GEMINI_API_KEY");
        }
        if (candidate == null || candidate.isBlank()) {
            candidate = System.getenv("GOOGLE_API_KEY");
        }
        if (candidate == null) {
            return "";
        }
        String trimmed = candidate.trim();
        if ((trimmed.startsWith("\"") && trimmed.endsWith("\""))
                || (trimmed.startsWith("'") && trimmed.endsWith("'"))) {
            trimmed = trimmed.substring(1, trimmed.length() - 1).trim();
        }
        return trimmed;
    }

    public boolean isLiveGeminiEnabled() {
        return !apiKey.isBlank();
    }

    public List<ActionRecommendation> generatePrioritizedActions(
            Long householdId,
            String cityKey,
            String gridId,
            int aqi,
            String grapStage,
            String dominantTrigger,
            boolean isMoving,
            boolean inversionSpike,
            List<FamilyMember> members,
            String latestMood,
            String activePersona) {

        Map<String, Object> sanitized = promptSanitizer.buildSanitizedPayload(
                householdId, cityKey, gridId, aqi, grapStage,
                dominantTrigger, isMoving, members, latestMood, activePersona
        );

        if (!isLiveGeminiEnabled()) {
            return ruleEngine.generateRemedies(
                    householdId, aqi, grapStage, dominantTrigger, isMoving, inversionSpike, latestMood, members
            );
        }

        try {
            String rawResponse = callGeminiGenerateContent(sanitized);
            List<ActionRecommendation> parsed = parseGeminiRecommendations(
                    rawResponse, householdId, grapStage, dominantTrigger, members);
            if (!parsed.isEmpty()) {
                return parsed;
            }
        } catch (Exception ex) {
            log.warn("Gemini GenAI call failed or fell back to smart simulator: {}", ex.getMessage());
        }

        return ruleEngine.generateRemedies(
                householdId, aqi, grapStage, dominantTrigger, isMoving, inversionSpike, latestMood, members
        );
    }

    private String callGeminiGenerateContent(Map<String, Object> sanitized) {
        String systemPrompt = """
                You are VayuKavach AI, an Indian urban air-pollution & CPCB GRAP health assistant.
                Return STRICT JSON ONLY: an array of max 3 prioritized actions for the anonymized household below.
                Use practical Indian remedies (wet-mopping vs dry broom, damp cloth draft-stoppers, kitchen exhaust during tadka,
                steam/saline rinse, N95/N99 nose-clip fit check, two-wheeler to AC Metro switch).
                Keep each title under 55 chars and description under 150 chars. Provide both English and Hindi (Devanagari).
                JSON item schema:
                [{"personaType":"SENIOR|ADULT|KID","titleEn":"...","titleHi":"...","descriptionEn":"...","descriptionHi":"...","category":"INDOOR_SHIELD|COMMUTE_SWITCH|HOUSEHOLD_HYGIENE|REROUTE_MASK","estimatedPm25SavedUg":45.0,"estimatedCo2SavedG":600.0,"triggerReason":"..."}]
                Sanitized Input Context:
                """ + promptSanitizer.toPrettyJson(sanitized);

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", systemPrompt)))),
                "generationConfig", Map.of(
                        "responseMimeType", "application/json",
                        "temperature", 0.3
                )
        );

        return restClient.post()
                .uri("/v1beta/models/{model}:generateContent?key={key}", model, apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(String.class);
    }

    private List<ActionRecommendation> parseGeminiRecommendations(
            String rawResponse,
            Long householdId,
            String grapStage,
            String dominantTrigger,
            List<FamilyMember> members) throws Exception {
        JsonNode root = objectMapper.readTree(rawResponse);
        String jsonText = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText();
        if (jsonText == null || jsonText.isBlank()) {
            throw new IllegalStateException("Empty Gemini response");
        }
        String trimmed = jsonText.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceFirst("^```[a-zA-Z]*\\s*", "").replaceFirst("\\s*```$", "").trim();
        }

        List<Map<String, Object>> parsed = objectMapper.readValue(trimmed, new TypeReference<>() {});
        List<ActionRecommendation> results = new ArrayList<>();
        int priority = 1;
        for (Map<String, Object> item : parsed) {
            if (results.size() >= 3) break;
            results.add(toActionRecommendation(item, householdId, priority++, grapStage, dominantTrigger, members));
        }
        return results;
    }

    private ActionRecommendation toActionRecommendation(
            Map<String, Object> item,
            Long householdId,
            int priority,
            String grapStage,
            String dominantTrigger,
            List<FamilyMember> members) {
        ActionRecommendation rec = new ActionRecommendation();
        rec.setHouseholdId(householdId);
        String pType = String.valueOf(item.getOrDefault("personaType", "ADULT")).toUpperCase();
        if (!List.of("SENIOR", "ADULT", "KID").contains(pType)) {
            pType = "ADULT";
        }
        rec.setPersonaType(pType);
        String finalPType = pType;
        rec.setMemberId(members.stream()
                .filter(m -> finalPType.equals(m.getPersonaType()))
                .map(FamilyMember::getId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null));
        rec.setTitleEn(truncate(String.valueOf(item.getOrDefault("titleEn", "Indoor Smog Shield")), 190));
        rec.setTitleHi(truncate(String.valueOf(item.getOrDefault("titleHi", "घर के अंदर स्मॉग से बचाव")), 230));
        rec.setDescriptionEn(truncate(String.valueOf(item.getOrDefault("descriptionEn", "Keep windows sealed and wear N95 outdoors.")), 580));
        rec.setDescriptionHi(truncate(String.valueOf(item.getOrDefault("descriptionHi", "खिड़कियां बंद रखें और बाहर एन95 पहनें।")), 680));
        rec.setCategory(truncate(String.valueOf(item.getOrDefault("category", "INDOOR_SHIELD")), 45));
        rec.setPriority(priority);
        rec.setStatus("PENDING");
        rec.setEstimatedPm25SavedUg(toDouble(item.get("estimatedPm25SavedUg"), 35.0));
        rec.setEstimatedCo2SavedG(toDouble(item.get("estimatedCo2SavedG"), 250.0));
        rec.setGrapStage(grapStage);
        rec.setTriggerReason(truncate(String.valueOf(item.getOrDefault("triggerReason", dominantTrigger)), 155));
        return rec;
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max);
    }

    private double toDouble(Object val, double fallback) {
        if (val instanceof Number n) return n.doubleValue();
        try {
            return val != null ? Double.parseDouble(val.toString()) : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }
}
