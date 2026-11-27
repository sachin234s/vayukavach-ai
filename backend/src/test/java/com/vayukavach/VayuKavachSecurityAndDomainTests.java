package com.vayukavach;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vayukavach.config.DatabaseUrlEnvironmentPostProcessor;
import com.vayukavach.domain.FamilyMember;
import com.vayukavach.dto.DashboardDtos.CpcbStatusDto;
import com.vayukavach.security.AesGcmAttributeConverter;
import com.vayukavach.security.PromptSanitizer;
import com.vayukavach.service.CpcbAqiCalculator;
import com.vayukavach.service.GeoHashUtil;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.cache.support.NoOpCacheManager;
import org.springframework.mock.env.MockEnvironment;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class VayuKavachSecurityAndDomainTests {

    @Test
    void aesGcmEncryptsAndDecryptsHealthConditions() {
        AesGcmAttributeConverter converter = new AesGcmAttributeConverter();
        converter.setEncryptionKey("Test-AES256-Key-VayuKavach-2026!");

        String plain = "Mild Bronchial Asthma & Hypertension";
        String cipher = converter.convertToDatabaseColumn(plain);

        assertThat(cipher).startsWith("ENC:v1:");
        assertThat(cipher).doesNotContain("Asthma");
        assertThat(converter.convertToEntityAttribute(cipher)).isEqualTo(plain);
    }

    @Test
    void promptSanitizerStripsAllPii() {
        PromptSanitizer sanitizer = new PromptSanitizer(new NoOpCacheManager(), new ObjectMapper());
        FamilyMember member = new FamilyMember();
        member.setAnonymizedCode("Member_A: Senior_72_Asthma");
        member.setDisplayName("Rajesh Sharma");
        member.setHealthConditions("Rajesh has asthma, email rajesh@example.com, phone +91 9876543210, near 28.646912, 77.316412");

        Map<String, Object> sanitized = sanitizer.buildSanitizedPayload(
                1L, "DELHI", "DEL_2865_7731", 386, "STAGE_III",
                "Call 9876543210 at 28.646912", true, List.of(member), "BREATHLESS", "SENIOR"
        );

        String json = sanitizer.toPrettyJson(sanitized);
        assertThat(json).doesNotContain("rajesh@example.com");
        assertThat(json).doesNotContain("9876543210");
        assertThat(json).doesNotContain("28.646912");
        assertThat(json).contains("Member_A: Senior_72_Asthma");
        assertThat(json).contains("DEL_2865_7731");
    }

    @Test
    void cpcbAqiBreakpointsAndGrapStagesAreStrict() {
        CpcbAqiCalculator calc = new CpcbAqiCalculator();

        CpcbStatusDto good = calc.evaluateStatus(42, "ALL", false);
        assertThat(good.category()).isEqualTo("Good");
        assertThat(good.colorHex()).isEqualTo("#15803D");
        assertThat(good.grapStage()).isEqualTo("NORMAL");

        CpcbStatusDto poor = calc.evaluateStatus(245, "ALL", false);
        assertThat(poor.category()).isEqualTo("Poor");
        assertThat(poor.grapStage()).isEqualTo("STAGE_I");

        CpcbStatusDto veryPoor = calc.evaluateStatus(386, "SENIOR", false);
        assertThat(veryPoor.category()).isEqualTo("Very Poor");
        assertThat(veryPoor.grapStage()).isEqualTo("STAGE_II");
        assertThat(veryPoor.trafficLight()).isEqualTo("AVOID");

        CpcbStatusDto stageThreeBoundary = calc.evaluateStatus(450, "ALL", false);
        assertThat(stageThreeBoundary.grapStage()).isEqualTo("STAGE_III");

        CpcbStatusDto severePlus = calc.evaluateStatus(462, "ALL", true);
        assertThat(severePlus.category()).isEqualTo("Severe");
        assertThat(severePlus.grapStage()).isEqualTo("STAGE_IV");

        // CPCB NAQI PM2.5 breakpoint consistency (301-400 -> 121-250 ug/m3; 101-200 -> 61-90 ug/m3)
        assertThat(calc.estimatePm25ForAqi(386)).isBetween(121.0, 250.0);
        assertThat(calc.estimatePm25ForAqi(178)).isBetween(61.0, 90.0);
        assertThat(calc.estimatePm10ForAqi(386)).isBetween(351.0, 430.0);
    }

    @Test
    void geoHashSnapsToApprox300mGrid() {
        GeoHashUtil geo = new GeoHashUtil();
        GeoHashUtil.SnappedGrid g1 = geo.snapTo300mGrid("DELHI", 28.646912, 77.316421);
        GeoHashUtil.SnappedGrid g2 = geo.snapTo300mGrid("DELHI", 28.646999, 77.316499);

        assertThat(g1.gridId()).startsWith("DEL_");
        assertThat(g1.gridId()).isEqualTo(g2.gridId());
        assertThat(geo.haversineKm(28.6469, 77.3164, 28.6315, 77.3282)).isBetween(1.5, 2.5);
    }

    @Test
    void databaseUrlPostProcessorHandlesNeonPoolerAndPsqlPrefix() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("DATABASE_URL", "psql 'postgresql://neondb_owner:secretPass@ep-test-pooler.ap-southeast-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require'");
        new DatabaseUrlEnvironmentPostProcessor().postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://ep-test-pooler.ap-southeast-1.aws.neon.tech:5432/neondb?sslmode=require");
        assertThat(env.getProperty("spring.datasource.username")).isEqualTo("neondb_owner");
        assertThat(env.getProperty("spring.datasource.password")).isEqualTo("secretPass");
    }
}
