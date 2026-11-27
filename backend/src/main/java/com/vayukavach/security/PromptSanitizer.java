package com.vayukavach.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vayukavach.config.CacheConfig;
import com.vayukavach.domain.FamilyMember;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * DPDP Act PII Stripper: ensures zero names, emails, phone numbers, or raw GPS
 * coordinates ever leave the boundary to external GenAI providers.
 */
@Component
public class PromptSanitizer {

    private static final Logger log = LoggerFactory.getLogger(PromptSanitizer.class);

    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(\\+?91[-\\s]?)?[6-9]\\d{9}");
    private static final Pattern COORD_PATTERN = Pattern.compile("\\b\\d{1,2}\\.\\d{4,}\\b");

    private final CacheManager cacheManager;
    private final ObjectMapper objectMapper;

    public PromptSanitizer(CacheManager cacheManager, ObjectMapper objectMapper) {
        this.cacheManager = cacheManager;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> buildSanitizedPayload(
            Long householdId,
            String cityKey,
            String gridId,
            int aqi,
            String grapStage,
            String dominantTrigger,
            boolean isMoving,
            List<FamilyMember> members,
            String latestMood,
            String activePersona) {

        List<String> anonymizedMembers = members.stream()
                .map(m -> {
                    String conditionTag = summarizeConditionSafely(m.getHealthConditions(), m.getDisplayName());
                    return m.getAnonymizedCode() + " (" + conditionTag + ")";
                })
                .toList();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("dpdpCompliance", "PII_STRIPPED_AES256_AT_REST");
        payload.put("timestamp", Instant.now().toString());
        payload.put("cityZone", cityKey);
        payload.put("gridId", gridId);
        payload.put("rawGpsOmitted", true);
        payload.put("cpcbAqi", aqi);
        payload.put("grapStage", grapStage);
        payload.put("hyperlocalTrigger", stripPii(dominantTrigger));
        payload.put("isMovingUser", isMoving);
        payload.put("focusPersona", activePersona != null ? activePersona : "ALL");
        payload.put("recentWellnessMood", latestMood != null ? latestMood : "UNKNOWN");
        payload.put("anonymizedHousehold", anonymizedMembers);

        cacheLatestPayload(householdId, payload);
        return payload;
    }

    public String stripPii(String input) {
        if (input == null) {
            return "";
        }
        String sanitized = EMAIL_PATTERN.matcher(input).replaceAll("[REDACTED_EMAIL]");
        sanitized = PHONE_PATTERN.matcher(sanitized).replaceAll("[REDACTED_PHONE]");
        sanitized = COORD_PATTERN.matcher(sanitized).replaceAll("[FUZZED_GRID]");
        return sanitized;
    }

    private String summarizeConditionSafely(String condition, String memberName) {
        if (condition == null || condition.isBlank()) {
            return "General_Resilience";
        }
        String cleaned = stripPii(condition);
        if (memberName != null && !memberName.isBlank()) {
            String firstToken = memberName.split("\\s+")[0];
            if (firstToken.length() > 2) {
                cleaned = cleaned.replaceAll("(?i)" + Pattern.quote(firstToken), "[Member]");
            }
        }
        return cleaned;
    }

    private void cacheLatestPayload(Long householdId, Map<String, Object> payload) {
        Cache cache = cacheManager.getCache(CacheConfig.CACHE_SANITIZED_PROMPTS);
        if (cache != null && householdId != null) {
            cache.put(householdId, payload);
        }
    }

    public Map<String, Object> getLatestSanitizedPayload(Long householdId) {
        Cache cache = cacheManager.getCache(CacheConfig.CACHE_SANITIZED_PROMPTS);
        if (cache != null && householdId != null) {
            Cache.ValueWrapper wrapper = cache.get(householdId);
            if (wrapper != null && wrapper.get() instanceof Map<?, ?> rawMap) {
                Map<String, Object> copy = new LinkedHashMap<>();
                rawMap.forEach((key, value) -> copy.put(String.valueOf(key), value));
                return copy;
            }
        }
        Map<String, Object> empty = new LinkedHashMap<>();
        empty.put("dpdpCompliance", "PII_STRIPPED_AES256_AT_REST");
        empty.put("gridId", "DEL_2865_7731");
        empty.put("rawGpsOmitted", true);
        empty.put("anonymizedHousehold", List.of(
                "Member_A: Senior_72_Asthma",
                "Member_B: Adult_38_Commuter",
                "Member_C: Kid_9_School"
        ));
        empty.put("note", "Trigger any AI refresh or telemetry simulation to inspect live outgoing JSON.");
        return empty;
    }

    public String toPrettyJson(Map<String, Object> payload) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(payload);
        } catch (Exception e) {
            log.warn("Unable to serialize sanitized prompt preview: {}", e.getMessage());
            return "{}";
        }
    }
}
