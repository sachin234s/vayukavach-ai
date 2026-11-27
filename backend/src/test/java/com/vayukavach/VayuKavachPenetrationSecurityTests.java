package com.vayukavach;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class VayuKavachPenetrationSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void securityHeadersAndCspAreEnforced() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "SAMEORIGIN"))
                .andExpect(header().exists("Content-Security-Policy"))
                .andExpect(header().exists("Permissions-Policy"))
                .andExpect(header().exists("Referrer-Policy"));
    }

    @Test
    void crossHouseholdIdorIsBlocked() throws Exception {
        // Register Household A
        MvcResult resA = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "idor.alpha@example.com",
                                  "password": "AlphaPassword123",
                                  "displayName": "Alpha User",
                                  "familyName": "Alpha Family",
                                  "cityKey": "DELHI"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String tokenA = objectMapper.readTree(resA.getResponse().getContentAsString()).path("token").asText();

        // Get Household A's member ID
        MvcResult membersA = mockMvc.perform(get("/api/v1/members")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();
        long memberAId = objectMapper.readTree(membersA.getResponse().getContentAsString()).get(0).path("id").asLong();

        // Register Household B
        MvcResult resB = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "idor.beta@example.com",
                                  "password": "BetaPassword123",
                                  "displayName": "Beta User",
                                  "familyName": "Beta Family",
                                  "cityKey": "MUMBAI"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String tokenB = objectMapper.readTree(resB.getResponse().getContentAsString()).path("token").asText();

        // Household B attempts to overwrite Household A's member UI preferences (IDOR)
        mockMvc.perform(patch("/api/v1/members/{id}/preferences", memberAId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seniorMode\":true,\"lang\":\"hi\",\"activeTab\":\"history\",\"commuteKm\":1,\"compactMap\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Family member not found"));

        // Tampered JWT does not authenticate as Household A
        String tamperedToken = tokenA.substring(0, tokenA.length() - 6) + "XXXXXX";
        MvcResult tamperedMe = mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + tamperedToken))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(objectMapper.readTree(tamperedMe.getResponse().getContentAsString()).path("authenticated").asBoolean())
                .isFalse();
    }

    @Test
    void forgottenHouseholdJwtCannotFallBackToDemoAndCannotLogin() throws Exception {
        MvcResult reg = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "forget.me@example.com",
                                  "password": "ForgetPassword123",
                                  "displayName": "Meera",
                                  "familyName": "Meera Family",
                                  "cityKey": "PUNE"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(reg.getResponse().getContentAsString()).path("token").asText();

        mockMvc.perform(delete("/api/v1/privacy/forget")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FORGOTTEN"));

        // Re-using JWT after deletion must return 401 Unauthorized, NEVER fall back to SHARMA_DEMO
        mockMvc.perform(get("/api/v1/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        // Login after forget must fail
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"forget.me@example.com\",\"password\":\"ForgetPassword123\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void xssTagsStrippedAndInvalidCoordinatesRejected() throws Exception {
        MvcResult pinRes = mockMvc.perform(post("/api/v1/hazards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cityKey": "DELHI",
                                  "lat": 28.645,
                                  "lon": 77.315,
                                  "triggerType": "Smoke <script>alert(1)</script>",
                                  "label": "<img src=x onerror=alert(1)>Dust"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode pin = objectMapper.readTree(pinRes.getResponse().getContentAsString());
        assertThat(pin.path("stationName").asText()).doesNotContain("<").doesNotContain(">");
        assertThat(pin.path("dominantTrigger").asText()).doesNotContain("<").doesNotContain(">");

        // Invalid latitude (>90) must fail validation cleanly with 400 JSON
        mockMvc.perform(post("/api/v1/hazards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cityKey": "DELHI",
                                  "lat": 250.0,
                                  "lon": 77.315,
                                  "triggerType": "Smoke"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());
    }

    @Test
    void authLoginRateLimitingBlocksBruteForce() throws Exception {
        int lastStatus = 200;
        for (int i = 0; i < 25; i++) {
            lastStatus = mockMvc.perform(post("/api/v1/auth/login")
                            .with(req -> {
                                req.setRemoteAddr("10.20.30.40");
                                return req;
                            })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"nobody@example.com\",\"password\":\"WrongPass123\"}"))
                    .andReturn().getResponse().getStatus();
            if (lastStatus == 429) {
                break;
            }
        }
        assertThat(lastStatus).isEqualTo(429);
    }
}
