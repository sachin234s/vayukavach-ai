package com.vayukavach.service;

import com.vayukavach.dto.DashboardDtos.CpcbStatusDto;
import com.vayukavach.dto.DashboardDtos.HourlyForecastDto;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Strict Indian Central Pollution Control Board (CPCB) NAQI 0-500 scale
 * and CAQM GRAP (Graded Response Action Plan) Stage I-IV advisory engine.
 */
@Service
public class CpcbAqiCalculator {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final String DEFAULT_TEXT_COLOR = "#FFFFFF";

    private record AqiBand(
            int maxAqi,
            String category,
            String categoryHi,
            String colorHex,
            double waitThreshold,
            double avoidThreshold,
            String verdictEn,
            String verdictHi) {}

    private record GrapBand(int minAqi, String stage, String advisoryEn, String advisoryHi) {}

    private static final List<AqiBand> AQI_BANDS = List.of(
            new AqiBand(50, "Good", "अच्छा", "#15803D", Double.MAX_VALUE, Double.MAX_VALUE,
                    "Clean air. Safe for outdoor walks and school play.",
                    "साफ़ हवा। बाहर टहलने और बच्चों के खेलने के लिए सुरक्षित।"),
            new AqiBand(100, "Satisfactory", "संतोषजनक", "#65A30D", 1.3, Double.MAX_VALUE,
                    "Acceptable air. Seniors with asthma should carry rescue inhaler outdoors.",
                    "हवा ठीक है। अस्थमा वाले बुजुर्ग बाहर जाते समय इनहेलर साथ रखें।"),
            new AqiBand(200, "Moderately Polluted", "मध्यम प्रदूषित", "#D97706", 1.2, Double.MAX_VALUE,
                    "Limit prolonged roadside exposure. Use N95 mask on two-wheelers.",
                    "सड़क किनारे ज़्यादा देर न रुकें। दोपहिया पर एन95 मास्क पहनें।"),
            new AqiBand(300, "Poor", "खराब", "#EA580C", 0.0, 1.2,
                    "Unhealthy for Seniors & Kids. Move exercise indoors and wear N95 outdoors.",
                    "बुजुर्गों और बच्चों के लिए हानिकारक। घर के अंदर रहें और बाहर एन95 पहनें।"),
            new AqiBand(400, "Very Poor", "बहुत खराब", "#DC2626", 0.0, 0.0,
                    "Severe respiratory risk. Keep doors sealed; avoid morning/evening walks.",
                    "सांस का गंभीर जोखिम। दरवाज़े बंद रखें; सुबह-शाम की सैर न करें।"),
            new AqiBand(500, "Severe", "गंभीर", "#881337", 0.0, 0.0,
                    "Health emergency level. Stay indoors, run HEPA/wet-mop, N99 if urgent.",
                    "स्वास्थ्य आपातकाल स्तर। घर के अंदर रहें, गीला पोंछा लगाएं, बाहर एन99 पहनें।")
    );

    private static final List<GrapBand> GRAP_BANDS = List.of(
            new GrapBand(451, "STAGE_IV",
                    "GRAP Stage IV (Severe+, AQI > 450): Truck entry banned, schools shift online, indoor shelter advised.",
                    "GRAP चरण IV (अति गंभीर, AQI > 450): भारी वाहन बंद, स्कूल ऑनलाइन, घर के अंदर रहें।"),
            new GrapBand(401, "STAGE_III",
                    "GRAP Stage III (Severe): Non-essential construction & BS-III/IV vehicles restricted.",
                    "GRAP चरण III (गंभीर): निर्माण कार्य और पुराने डीज़ल/पेट्रोल वाहनों पर रोक।"),
            new GrapBand(301, "STAGE_II",
                    "GRAP Stage II (Very Poor): DG sets curbed, mechanical road sweeping & Metro frequency boosted.",
                    "GRAP चरण II (बहुत खराब): जनरेटर सेट सीमित, पानी का छिड़काव और मेट्रो फेरे बढ़ाए गए।"),
            new GrapBand(201, "STAGE_I",
                    "GRAP Stage I (Poor): Anti-smog dust control active; avoid open garbage burning.",
                    "GRAP चरण I (खराब): धूल नियंत्रण लागू; खुले में कचरा जलाने से बचें।"),
            new GrapBand(0, "NORMAL",
                    "No GRAP emergency curbs active. Standard urban clean-air vigilance.",
                    "कोई GRAP प्रतिबंध सक्रिय नहीं। सामान्य स्वच्छ वायु सावधानी रखें।")
    );

    private static final double[][] PM25_BREAKPOINTS = {
            {0, 50, 0, 30}, {50, 100, 30, 60}, {100, 200, 60, 90},
            {200, 300, 90, 120}, {300, 400, 120, 250}, {400, 500, 250, 380}
    };

    private static final double[][] PM10_BREAKPOINTS = {
            {0, 50, 0, 50}, {50, 100, 50, 100}, {100, 200, 100, 250},
            {200, 300, 250, 350}, {300, 400, 350, 430}, {400, 500, 430, 550}
    };

    /**
     * Evaluates CPCB NAQI category, active GRAP stage, safe outdoor window, and persona traffic light.
     */
    public CpcbStatusDto evaluateStatus(int aqi, String persona, boolean inversionSpike) {
        int clamped = Math.max(0, Math.min(500, aqi));
        double sensitivity = personaSensitivity(persona);
        AqiBand band = resolveAqiBand(clamped);
        GrapBand grap = resolveGrapBand(clamped);
        String trafficLight = resolveTrafficLight(band, sensitivity);
        String[] window = resolveOutdoorWindow(clamped, inversionSpike);

        return new CpcbStatusDto(
                clamped,
                band.category(),
                band.categoryHi(),
                band.colorHex(),
                DEFAULT_TEXT_COLOR,
                band.verdictEn(),
                band.verdictHi(),
                window[0],
                window[1],
                trafficLight,
                grap.stage(),
                grap.advisoryEn(),
                grap.advisoryHi()
        );
    }

    /**
     * Projects the next 12 hours in IST incorporating Indian winter diurnal boundary-layer curves.
     */
    public List<HourlyForecastDto> build12HourForecast(int baseAqi, boolean inversionSpike) {
        int startHour = LocalTime.now(IST).getHour();
        List<HourlyForecastDto> list = new ArrayList<>(12);

        for (int i = 0; i < 12; i++) {
            int hour = (startHour + i) % 24;
            double factor = diurnalFactorForHour(hour, inversionSpike);
            String trigger = diurnalTriggerForHour(hour);

            if (inversionSpike && i >= 1 && i <= 4) {
                factor = Math.max(factor, 1.35);
                trigger = "Predicted Smog Inversion Spike";
            }

            int predicted = Math.max(25, Math.min(495, (int) Math.round(baseAqi * factor)));
            CpcbStatusDto status = evaluateStatus(predicted, "ALL", inversionSpike);
            list.add(new HourlyForecastDto(
                    String.format("%02d:00", hour),
                    hour,
                    predicted,
                    status.category(),
                    status.colorHex(),
                    status.trafficLight(),
                    trigger
            ));
        }
        return list;
    }

    /**
     * Official CPCB NAQI inverse interpolation for PM2.5 (24-hr avg, ug/m3).
     */
    public double estimatePm25ForAqi(int aqi) {
        return interpolateConcentration(aqi, PM25_BREAKPOINTS);
    }

    /**
     * Official CPCB NAQI inverse interpolation for PM10 (24-hr avg, ug/m3).
     */
    public double estimatePm10ForAqi(int aqi) {
        return interpolateConcentration(aqi, PM10_BREAKPOINTS);
    }

    private double personaSensitivity(String persona) {
        return switch (persona == null ? "ALL" : persona.toUpperCase()) {
            case "SENIOR" -> 1.35;
            case "KID" -> 1.25;
            case "ADULT" -> 1.0;
            default -> 1.15;
        };
    }

    private AqiBand resolveAqiBand(int clamped) {
        return AQI_BANDS.stream()
                .filter(band -> clamped <= band.maxAqi())
                .findFirst()
                .orElse(AQI_BANDS.get(AQI_BANDS.size() - 1));
    }

    private GrapBand resolveGrapBand(int clamped) {
        return GRAP_BANDS.stream()
                .filter(band -> clamped >= band.minAqi())
                .findFirst()
                .orElse(GRAP_BANDS.get(GRAP_BANDS.size() - 1));
    }

    private String resolveTrafficLight(AqiBand band, double sensitivity) {
        if (sensitivity > band.avoidThreshold()) {
            return "AVOID";
        }
        if (sensitivity > band.waitThreshold()) {
            return "WAIT";
        }
        return "GO";
    }

    private String[] resolveOutdoorWindow(int clamped, boolean inversionSpike) {
        if (inversionSpike || clamped >= 350) {
            return new String[]{
                    "Best outdoor window: 1:30 PM – 3:00 PM (Brief Solar Mixing)",
                    "बाहर जाने का सबसे सही समय: दोपहर 1:30 – 3:00 बजे"
            };
        }
        if (clamped >= 201) {
            return new String[]{
                    "Best outdoor window: 1:00 PM – 3:30 PM",
                    "बाहर जाने का सबसे सही समय: दोपहर 1:00 – 3:30 बजे"
            };
        }
        return new String[]{
                "Best outdoor window: 11:00 AM – 4:30 PM",
                "बाहर जाने का सबसे सही समय: सुबह 11:00 – शाम 4:30 बजे"
        };
    }

    private double diurnalFactorForHour(int hour, boolean inversionSpike) {
        if (hour >= 12 && hour <= 15) return 0.68;
        if (hour >= 19 || hour <= 1) return inversionSpike ? 1.32 : 1.18;
        if (hour >= 6 && hour <= 9) return 1.15;
        return 0.94;
    }

    private String diurnalTriggerForHour(int hour) {
        if (hour >= 12 && hour <= 15) return "Afternoon solar mixing";
        if (hour >= 19 || hour <= 1) return "Evening thermal inversion";
        if (hour >= 6 && hour <= 9) return "Morning inversion & rush hour";
        return "Moderate boundary layer";
    }

    private double interpolateConcentration(int aqi, double[][] bands) {
        int clamped = Math.max(0, Math.min(500, aqi));
        for (double[] b : bands) {
            if (clamped <= b[1]) {
                double ratio = (clamped - b[0]) / (b[1] - b[0]);
                return Math.round((b[2] + ratio * (b[3] - b[2])) * 10.0) / 10.0;
            }
        }
        return bands[bands.length - 1][3];
    }
}
