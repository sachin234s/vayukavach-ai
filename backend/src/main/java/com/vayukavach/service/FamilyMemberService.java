package com.vayukavach.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vayukavach.domain.FamilyMember;
import com.vayukavach.domain.Household;
import com.vayukavach.dto.HouseholdDtos.CreateMemberRequest;
import com.vayukavach.dto.HouseholdDtos.FamilyMemberDto;
import com.vayukavach.dto.HouseholdDtos.MemberUiPreferencesDto;
import com.vayukavach.repository.FamilyMemberRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * Manages household family member profiles, sensitivity weights, and per-member saved UI state.
 */
@Service
public class FamilyMemberService {

    private static final Logger log = LoggerFactory.getLogger(FamilyMemberService.class);
    private static final Set<String> VALID_PERSONAS = Set.of("KID", "ADULT", "SENIOR");
    private static final String DEFAULT_PREFS_JSON =
            "{\"seniorMode\":false,\"lang\":\"en\",\"activeTab\":\"live\",\"commuteKm\":10,\"compactMap\":false}";

    private final HouseholdContextService contextService;
    private final FamilyMemberRepository memberRepository;
    private final DtoMapper dtoMapper;
    private final ObjectMapper objectMapper;

    public FamilyMemberService(
            HouseholdContextService contextService,
            FamilyMemberRepository memberRepository,
            DtoMapper dtoMapper,
            ObjectMapper objectMapper) {
        this.contextService = contextService;
        this.memberRepository = memberRepository;
        this.dtoMapper = dtoMapper;
        this.objectMapper = objectMapper;
    }

    /**
     * Lists all members belonging to the active household in insertion order.
     */
    @Transactional(readOnly = true)
    public List<FamilyMemberDto> getFamilyMembers() {
        Household household = contextService.resolveCurrentHousehold();
        return memberRepository.findByHouseholdIdOrderByIdAsc(household.getId())
                .stream()
                .map(this::toMemberDto)
                .toList();
    }

    /**
     * Adds a new member with DPDP anonymized AI persona code and default UI preferences.
     */
    @Transactional
    public FamilyMemberDto createFamilyMember(CreateMemberRequest req) {
        Household household = contextService.resolveCurrentHousehold();
        List<FamilyMember> existing = memberRepository.findByHouseholdIdOrderByIdAsc(household.getId());

        String persona = normalizePersona(req.personaType());
        char letter = (char) ('A' + Math.min(25, existing.size()));
        String codePrefix = switch (persona) {
            case "SENIOR" -> "Senior";
            case "KID" -> "Kid";
            default -> "Adult";
        };
        double sensitivity = switch (persona) {
            case "SENIOR" -> 1.45;
            case "KID" -> 1.35;
            default -> 1.15;
        };

        FamilyMember member = new FamilyMember();
        member.setHouseholdId(household.getId());
        member.setPersonaType(persona);
        member.setAnonymizedCode("Member_" + letter + ": " + codePrefix + "_" + req.age());
        member.setDisplayName(dtoMapper.sanitizePlainText(req.displayName()) + " (" + req.age() + ")");
        member.setAge(req.age());
        member.setHealthConditions(
                req.healthConditions() != null && !req.healthConditions().isBlank()
                        ? dtoMapper.sanitizePlainText(req.healthConditions())
                        : "General Urban Smog Protection"
        );
        member.setSensitivityMultiplier(sensitivity);

        MemberUiPreferencesDto prefs = req.uiPreferences() != null
                ? req.uiPreferences()
                : defaultPreferencesFor(persona, household.getCityKey());
        member.setUiPreferencesJson(writePreferencesJson(prefs));
        return toMemberDto(memberRepository.save(member));
    }

    /**
     * Persists a member's personalized UI layout (senior scale, language, active tab, commute km).
     */
    @Transactional
    public FamilyMemberDto updateMemberPreferences(Long memberId, MemberUiPreferencesDto prefs) {
        Household household = contextService.resolveCurrentHousehold();
        FamilyMember member = memberRepository.findById(memberId)
                .filter(m -> m.getHouseholdId().equals(household.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Family member not found"));
        member.setUiPreferencesJson(writePreferencesJson(prefs));
        return toMemberDto(memberRepository.save(member));
    }

    /**
     * Removes a family member while enforcing a minimum of one profile per household.
     */
    @Transactional
    public void deleteFamilyMember(Long memberId) {
        Household household = contextService.resolveCurrentHousehold();
        List<FamilyMember> all = memberRepository.findByHouseholdIdOrderByIdAsc(household.getId());
        if (all.size() <= 1) {
            throw new IllegalArgumentException("Household must retain at least one family member.");
        }
        FamilyMember member = all.stream()
                .filter(m -> m.getId().equals(memberId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Family member not found"));
        memberRepository.delete(member);
    }

    /**
     * Converts a {@link FamilyMember} entity to an API DTO with deserialized UI preferences.
     */
    public FamilyMemberDto toMemberDto(FamilyMember member) {
        return new FamilyMemberDto(
                member.getId(),
                member.getPersonaType(),
                member.getAnonymizedCode(),
                member.getDisplayName(),
                member.getAge(),
                member.getHealthConditions(),
                member.getSensitivityMultiplier(),
                readPreferencesJson(member.getUiPreferencesJson(), member.getPersonaType())
        );
    }

    private String normalizePersona(String rawPersona) {
        String candidate = rawPersona == null ? "ADULT" : rawPersona.toUpperCase();
        return VALID_PERSONAS.contains(candidate) ? candidate : "ADULT";
    }

    private MemberUiPreferencesDto defaultPreferencesFor(String persona, String cityKey) {
        boolean isSenior = "SENIOR".equals(persona);
        return new MemberUiPreferencesDto(
                isSenior,
                isSenior ? "hi" : "en",
                "live",
                "ADULT".equals(persona) ? 12 : 4,
                false,
                cityKey
        );
    }

    private MemberUiPreferencesDto readPreferencesJson(String json, String personaType) {
        if (json != null && !json.isBlank()) {
            try {
                return objectMapper.readValue(json, MemberUiPreferencesDto.class);
            } catch (JsonProcessingException ex) {
                log.debug("Invalid stored UI preferences JSON for persona {}; falling back to defaults", personaType, ex);
            }
        }
        return new MemberUiPreferencesDto("SENIOR".equals(personaType), "en", "live", 10, false, "DELHI");
    }

    private String writePreferencesJson(MemberUiPreferencesDto prefs) {
        try {
            return objectMapper.writeValueAsString(prefs);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize member UI preferences; using defaults", ex);
            return DEFAULT_PREFS_JSON;
        }
    }
}
