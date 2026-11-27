package com.vayukavach.controller;

import com.vayukavach.config.JwtAuthenticationFilter.AuthenticatedPrincipal;
import com.vayukavach.config.JwtService;
import com.vayukavach.domain.*;
import com.vayukavach.dto.ApiDtos.*;
import com.vayukavach.repository.*;
import com.vayukavach.service.HouseholdContextService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserAccountRepository userRepo;
    private final HouseholdRepository householdRepo;
    private final FamilyMemberRepository memberRepo;
    private final ActionRecommendationRepository actionRepo;
    private final FilterEquipmentRepository filterRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final HouseholdContextService contextService;

    public AuthController(
            UserAccountRepository userRepo,
            HouseholdRepository householdRepo,
            FamilyMemberRepository memberRepo,
            ActionRecommendationRepository actionRepo,
            FilterEquipmentRepository filterRepo,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            HouseholdContextService contextService) {
        this.userRepo = userRepo;
        this.householdRepo = householdRepo;
        this.memberRepo = memberRepo;
        this.actionRepo = actionRepo;
        this.filterRepo = filterRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.contextService = contextService;
    }

    @PostMapping("/register")
    @Transactional
    public ResponseEntity<?> register(@Valid @RequestBody AuthRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepo.existsByEmail(email)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "An account with this email already exists."));
        }

        String city = (req.cityKey() == null || req.cityKey().isBlank()) ? "DELHI" : req.cityKey().toUpperCase();
        Household household = new Household();
        household.setHouseholdCode("FAM_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        household.setFamilyName(req.familyName() != null && !req.familyName().isBlank() ? req.familyName() : "My Household");
        household.setCityKey(city);
        household.setHomeGridId(city.substring(0, 3) + "_0000_0000");
        household = householdRepo.save(household);

        // Seed starter multi-generational profile for new user
        FamilyMember adult = new FamilyMember();
        adult.setHouseholdId(household.getId());
        adult.setPersonaType("ADULT");
        adult.setAnonymizedCode("Member_A: Adult_35_Commuter");
        adult.setDisplayName(req.displayName() != null && !req.displayName().isBlank() ? req.displayName() : "Primary Member");
        adult.setAge(35);
        adult.setHealthConditions("Urban Commute Exposure");
        adult.setSensitivityMultiplier(1.1);
        memberRepo.save(adult);

        FilterEquipment mask = new FilterEquipment();
        mask.setHouseholdId(household.getId());
        mask.setEquipmentType("N95_MASK");
        mask.setLabel("Personal N95 Mask");
        mask.setTotalCapacityHours(40);
        mask.setUsedHours(4.0);
        filterRepo.save(mask);

        ActionRecommendation starter = new ActionRecommendation();
        starter.setHouseholdId(household.getId());
        starter.setMemberId(adult.getId());
        starter.setPersonaType("ADULT");
        starter.setTitleEn("N95 Mask Fit Check + Wet-Mop Routine");
        starter.setTitleHi("एन95 मास्क जांचें और गीला पोंछा लगाएं");
        starter.setDescriptionEn("Ensure tight nose-bridge seal before stepping out and prefer wet mopping indoors.");
        starter.setDescriptionHi("बाहर जाने से पहले मास्क ठीक से लगाएं और घर में गीला पोंछा अपनाएं।");
        starter.setCategory("INDOOR_SHIELD");
        starter.setPriority(1);
        starter.setTriggerReason("Starter Protection Profile");
        actionRepo.save(starter);

        UserAccount account = new UserAccount();
        account.setEmail(email);
        account.setPasswordHash(passwordEncoder.encode(req.password()));
        account.setDisplayName(adult.getDisplayName());
        account.setHouseholdId(household.getId());
        userRepo.save(account);

        String token = jwtService.generateToken(email, household.getId(), account.getDisplayName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AuthResponse(token, email, account.getDisplayName(), household.getId(), household.getFamilyName(), household.getCityKey()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody AuthRequest req) {
        String email = req.email().trim().toLowerCase();
        return userRepo.findByEmail(email)
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .map(u -> {
                    Household h = householdRepo.findById(u.getHouseholdId()).orElseGet(contextService::getOrCreateDemoHousehold);
                    String token = jwtService.generateToken(u.getEmail(), h.getId(), u.getDisplayName());
                    return ResponseEntity.ok((Object) new AuthResponse(token, u.getEmail(), u.getDisplayName(), h.getId(), h.getFamilyName(), h.getCityKey()));
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Invalid email or password.")));
    }

    @GetMapping("/me")
    public Map<String, Object> me(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedPrincipal p) {
            Household h = householdRepo.findById(p.householdId()).orElseGet(contextService::getOrCreateDemoHousehold);
            return Map.of(
                    "authenticated", true,
                    "email", p.email(),
                    "displayName", p.displayName(),
                    "householdId", h.getId(),
                    "familyName", h.getFamilyName(),
                    "cityKey", h.getCityKey()
            );
        }
        Household demo = contextService.getOrCreateDemoHousehold();
        return Map.of(
                "authenticated", false,
                "demoMode", true,
                "familyName", demo.getFamilyName(),
                "cityKey", demo.getCityKey()
        );
    }
}
