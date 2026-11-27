package com.vayukavach.controller;

import com.vayukavach.config.JwtAuthenticationFilter.AuthenticatedPrincipal;
import com.vayukavach.config.JwtService;
import com.vayukavach.domain.ActionRecommendation;
import com.vayukavach.domain.FamilyMember;
import com.vayukavach.domain.FilterEquipment;
import com.vayukavach.domain.Household;
import com.vayukavach.domain.UserAccount;
import com.vayukavach.dto.AuthDtos.AuthRequest;
import com.vayukavach.dto.AuthDtos.AuthResponse;
import com.vayukavach.repository.ActionRecommendationRepository;
import com.vayukavach.repository.FamilyMemberRepository;
import com.vayukavach.repository.FilterEquipmentRepository;
import com.vayukavach.repository.HouseholdRepository;
import com.vayukavach.repository.UserAccountRepository;
import com.vayukavach.security.RateLimitService;
import com.vayukavach.service.DtoMapper;
import com.vayukavach.service.HouseholdContextService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
    private final RateLimitService rateLimitService;
    private final DtoMapper dtoMapper;

    public AuthController(
            UserAccountRepository userRepo,
            HouseholdRepository householdRepo,
            FamilyMemberRepository memberRepo,
            ActionRecommendationRepository actionRepo,
            FilterEquipmentRepository filterRepo,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            HouseholdContextService contextService,
            RateLimitService rateLimitService,
            DtoMapper dtoMapper) {
        this.userRepo = userRepo;
        this.householdRepo = householdRepo;
        this.memberRepo = memberRepo;
        this.actionRepo = actionRepo;
        this.filterRepo = filterRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.contextService = contextService;
        this.rateLimitService = rateLimitService;
        this.dtoMapper = dtoMapper;
    }

    @PostMapping("/register")
    @Transactional
    public ResponseEntity<?> register(@Valid @RequestBody AuthRequest req, HttpServletRequest httpReq) {
        if (!rateLimitService.tryConsume(httpReq.getRemoteAddr() + ":auth")) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Too many authentication attempts. Please wait a minute."));
        }
        String email = req.email().trim().toLowerCase();
        if (userRepo.existsByEmail(email)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "An account with this email already exists."));
        }

        Household household = createHousehold(req);
        FamilyMember primaryMember = createStarterMember(household.getId(), req.displayName());
        seedStarterFilterAndAction(household.getId(), primaryMember.getId());

        UserAccount account = new UserAccount();
        account.setEmail(email);
        account.setPasswordHash(passwordEncoder.encode(req.password()));
        account.setDisplayName(primaryMember.getDisplayName());
        account.setHouseholdId(household.getId());
        userRepo.save(account);

        String token = jwtService.generateToken(email, household.getId(), account.getDisplayName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AuthResponse(
                        token, email, account.getDisplayName(),
                        household.getId(), household.getFamilyName(), household.getCityKey()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody AuthRequest req, HttpServletRequest httpReq) {
        if (!rateLimitService.tryConsume(httpReq.getRemoteAddr() + ":auth")) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Too many login attempts. Please try again in 1 minute."));
        }
        String email = req.email().trim().toLowerCase();
        return userRepo.findByEmail(email)
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .map(u -> buildLoginSuccessResponse(u))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Invalid email or password.")));
    }

    @GetMapping("/me")
    public Map<String, Object> me(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedPrincipal principal) {
            Household h = householdRepo.findById(principal.householdId()).orElse(null);
            if (h == null) {
                return Map.of("authenticated", false, "error", "Household deleted");
            }
            return Map.of(
                    "authenticated", true,
                    "email", principal.email(),
                    "displayName", principal.displayName(),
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

    private Household createHousehold(AuthRequest req) {
        String city = (req.cityKey() == null || req.cityKey().isBlank()) ? "DELHI" : req.cityKey().toUpperCase();
        Household household = new Household();
        household.setHouseholdCode("FAM_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        household.setFamilyName(req.familyName() != null && !req.familyName().isBlank()
                ? dtoMapper.sanitizePlainText(req.familyName()) : "My Household");
        household.setCityKey(city);
        household.setHomeGridId(city.substring(0, Math.min(3, city.length())) + "_0000_0000");
        return householdRepo.save(household);
    }

    private FamilyMember createStarterMember(Long householdId, String rawDisplayName) {
        FamilyMember adult = new FamilyMember();
        adult.setHouseholdId(householdId);
        adult.setPersonaType("ADULT");
        adult.setAnonymizedCode("Member_A: Adult_35_Commuter");
        adult.setDisplayName(rawDisplayName != null && !rawDisplayName.isBlank()
                ? dtoMapper.sanitizePlainText(rawDisplayName) : "Primary Member");
        adult.setAge(35);
        adult.setHealthConditions("Urban Commute Exposure");
        adult.setSensitivityMultiplier(1.1);
        return memberRepo.save(adult);
    }

    private void seedStarterFilterAndAction(Long householdId, Long memberId) {
        FilterEquipment mask = new FilterEquipment();
        mask.setHouseholdId(householdId);
        mask.setEquipmentType("N95_MASK");
        mask.setLabel("Personal N95 Mask");
        mask.setTotalCapacityHours(40);
        mask.setUsedHours(4.0);
        filterRepo.save(mask);

        ActionRecommendation starter = new ActionRecommendation();
        starter.setHouseholdId(householdId);
        starter.setMemberId(memberId);
        starter.setPersonaType("ADULT");
        starter.setTitleEn("N95 Mask Fit Check + Wet-Mop Routine");
        starter.setTitleHi("एन95 मास्क जांचें और गीला पोंछा लगाएं");
        starter.setDescriptionEn("Ensure tight nose-bridge seal before stepping out and prefer wet mopping indoors.");
        starter.setDescriptionHi("बाहर जाने से पहले मास्क ठीक से लगाएं और घर में गीला पोंछा अपनाएं।");
        starter.setCategory("INDOOR_SHIELD");
        starter.setPriority(1);
        starter.setTriggerReason("Starter Protection Profile");
        actionRepo.save(starter);
    }

    private ResponseEntity<Object> buildLoginSuccessResponse(UserAccount user) {
        Household h = householdRepo.findById(user.getHouseholdId()).orElse(null);
        if (h == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Household data was deleted."));
        }
        String token = jwtService.generateToken(user.getEmail(), h.getId(), user.getDisplayName());
        return ResponseEntity.ok(new AuthResponse(
                token, user.getEmail(), user.getDisplayName(), h.getId(), h.getFamilyName(), h.getCityKey()));
    }
}
