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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class VayuKavachIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void zeroLoginDemoDashboardLoadsWeatherHistoryOutlookAndTelemetryWorks() throws Exception {
        MvcResult res = mockMvc.perform(get("/api/v1/dashboard?city=DELHI"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isDemoMode").value(true))
                .andExpect(jsonPath("$.familyName").value("Sharma Family (Demo)"))
                .andExpect(jsonPath("$.status.aqi").isNumber())
                .andExpect(jsonPath("$.weather.temperatureC").isNumber())
                .andExpect(jsonPath("$.history7d.length()").value(7))
                .andExpect(jsonPath("$.futureOutlook3d.length()").value(3))
                .andExpect(jsonPath("$.actions.length()").value(3))
                .andReturn();

        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        long firstActionId = root.path("actions").get(0).path("id").asLong();

        mockMvc.perform(patch("/api/v1/actions/{id}/status", firstActionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action.status").value("COMPLETED"))
                .andExpect(jsonPath("$.pm25SavedTotalUg").isNumber());

        // Location search
        mockMvc.perform(get("/api/v1/locations/search?q=Bengaluru"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cityKey").value("BENGALURU"));

        // Evaluate moving user interception near Delhi hotspot
        String evalPayload = """
                {
                  "cityKey": "DELHI",
                  "lat": 28.645,
                  "lon": 77.317,
                  "isMoving": true,
                  "speedKmh": 28.0,
                  "headingDeg": 135.0,
                  "simulateInversionSpike": false,
                  "focusPersona": "ADULT"
                }
                """;
        mockMvc.perform(post("/api/v1/telemetry/evaluate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(evalPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interceptionTriggered").value(true))
                .andExpect(jsonPath("$.gridId").value(org.hamcrest.Matchers.startsWith("DEL_")))
                .andExpect(jsonPath("$.suggestedRoutes.length()").value(2));
    }

    @Test
    void familyModeAddMemberAndPersistPerMemberUiPreferences() throws Exception {
        String createPayload = """
                {
                  "displayName": "Nani Ji",
                  "age": 69,
                  "personaType": "SENIOR",
                  "healthConditions": "Dust allergy and mild COPD"
                }
                """;
        MvcResult createRes = mockMvc.perform(post("/api/v1/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.displayName").value("Nani Ji (69)"))
                .andExpect(jsonPath("$.uiPreferences.seniorMode").value(true))
                .andReturn();

        long memberId = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("id").asLong();

        for (String langCode : java.util.List.of("hi", "kn", "ta", "mr", "bn", "en")) {
            String prefUpdate = """
                    {
                      "seniorMode": true,
                      "lang": "%s",
                      "activeTab": "history",
                      "commuteKm": 4,
                      "compactMap": true,
                      "preferredCity": "BENGALURU"
                    }
                    """.formatted(langCode);
            mockMvc.perform(patch("/api/v1/members/{id}/preferences", memberId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(prefUpdate))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.uiPreferences.activeTab").value("history"))
                    .andExpect(jsonPath("$.uiPreferences.lang").value(langCode))
                    .andExpect(jsonPath("$.uiPreferences.preferredCity").value("BENGALURU"));
        }

        mockMvc.perform(delete("/api/v1/members/{id}", memberId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELETED"));
    }

    @Test
    void jwtRegisterLoginAndPrivacyVaultWorkflow() throws Exception {
        String registerBody = """
                {
                  "email": "test.kapoor@example.com",
                  "password": "StrongPassword123",
                  "displayName": "Vikram Kapoor",
                  "familyName": "Kapoor Household",
                  "cityKey": "BENGALURU"
                }
                """;
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String token = objectMapper.readTree(regRes.getResponse().getContentAsString()).path("token").asText();
        assertThat(token).isNotBlank();

        mockMvc.perform(get("/api/v1/privacy/export")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.household.familyName").value("Kapoor Household"));

        mockMvc.perform(delete("/api/v1/privacy/forget")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FORGOTTEN"));
    }
}
