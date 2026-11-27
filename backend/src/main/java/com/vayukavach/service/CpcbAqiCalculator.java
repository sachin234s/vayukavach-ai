package com.vayukavach.service;

import com.vayukavach.dto.ApiDtos.CpcbStatusDto;
import com.vayukavach.dto.ApiDtos.HourlyForecastDto;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Strict Indian Central Pollution Control Board (CPCB) NAQI 0-500 scale
 * + GRAP (Graded Response Action Plan) Stage I-IV advisory engine.
 */
@Service
public class CpcbAqiCalculator {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    public CpcbStatusDto evaluateStatus(int aqi, String persona, boolean inversionSpike) {
        int clamped = Math.max(0, Math.min(500, aqi));
        double sensitivity = switch (persona == null ? "ALL" : persona.toUpperCase()) {
            case "SENIOR" -> 1.35;
            case "KID" -> 1.25;
            case "ADULT" -> 1.0;
            default -> 1.15;
        };

        String category;
        String categoryHi;
        String colorHex;
        String textColorHex;
        String trafficLight;
        String verdictEn;
        String verdictHi;

        if (clamped <= 50) {
            category = "Good";
            categoryHi = "अच्छा";
            colorHex = "#15803D";
            textColorHex = "#FFFFFF";
            trafficLight = "GO";
            verdictEn = "Clean air. Safe for outdoor walks and school play.";
            verdictHi = "साफ़ हवा। बाहर टहलने और बच्चों के खेलने के लिए सुरक्षित।";
        } else if (clamped <= 100) {
            category = "Satisfactory";
            categoryHi = "संतोषजनक";
            colorHex = "#65A30D";
            textColorHex = "#FFFFFF";
            trafficLight = sensitivity > 1.3 ? "WAIT" : "GO";
            verdictEn = "Acceptable air. Seniors with asthma should carry rescue inhaler outdoors.";
            verdictHi = "हवा ठीक है। अस्थमा वाले बुजुर्ग बाहर जाते समय इनहेलर साथ रखें।";
        } else if (clamped <= 200) {
            category = "Moderately Polluted";
            categoryHi = "मध्यम प्रदूषित";
            colorHex = "#D97706";
            textColorHex = "#FFFFFF";
            trafficLight = sensitivity > 1.2 ? "WAIT" : "GO";
            verdictEn = "Limit prolonged roadside exposure. Use N95 mask on two-wheelers.";
            verdictHi = "सड़क किनारे ज़्यादा देर न रुकें। दोपहिया पर एन95 मास्क पहनें।";
        } else if (clamped <= 300) {
            category = "Poor";
            categoryHi = "खराब";
            colorHex = "#EA580C";
            textColorHex = "#FFFFFF";
            trafficLight = sensitivity > 1.2 ? "AVOID" : "WAIT";
            verdictEn = "Unhealthy for Seniors & Kids. Move exercise indoors and wear N95 outdoors.";
            verdictHi = "बुजुर्गों और बच्चों के लिए हानिकारक। घर के अंदर रहें और बाहर एन95 पहनें।";
        } else if (clamped <= 400) {
            category = "Very Poor";
            categoryHi = "बहुत खराब";
            colorHex = "#DC2626";
            textColorHex = "#FFFFFF";
            trafficLight = "AVOID";
            verdictEn = "Severe respiratory risk. Keep doors sealed; avoid morning/evening walks.";
            verdictHi = "सांस का गंभीर जोखिम। दरवाज़े बंद रखें; सुबह-शाम की सैर न करें।";
        } else {
            category = "Severe";
            categoryHi = "गंभीर";
            colorHex = "#881337";
            textColorHex = "#FFFFFF";
            trafficLight = "AVOID";
            verdictEn = "Health emergency level. Stay indoors, run HEPA/wet-mop, N99 if urgent.";
            verdictHi = "स्वास्थ्य आपातकाल स्तर। घर के अंदर रहें, गीला पोंछा लगाएं, बाहर एन99 पहनें।";
        }

        String grapStage;
        String grapAdvisoryEn;
        String grapAdvisoryHi;

        if (clamped >= 451) {
            grapStage = "STAGE_IV";
            grapAdvisoryEn = "GRAP Stage IV (Severe+, AQI > 450): Truck entry banned, schools shift online, indoor shelter advised.";
            grapAdvisoryHi = "GRAP चरण IV (अति गंभीर, AQI > 450): भारी वाहन बंद, स्कूल ऑनलाइन, घर के अंदर रहें।";
        } else if (clamped >= 401) {
            grapStage = "STAGE_III";
            grapAdvisoryEn = "GRAP Stage III (Severe): Non-essential construction & BS-III/IV vehicles restricted.";
            grapAdvisoryHi = "GRAP चरण III (गंभीर): निर्माण कार्य और पुराने डीज़ल/पेट्रोल वाहनों पर रोक।";
        } else if (clamped >= 301) {
            grapStage = "STAGE_II";
            grapAdvisoryEn = "GRAP Stage II (Very Poor): DG sets curbed, mechanical road sweeping & Metro frequency boosted.";
            grapAdvisoryHi = "GRAP चरण II (बहुत खराब): जनरेटर सेट सीमित, पानी का छिड़काव और मेट्रो फेरे बढ़ाए गए।";
        } else if (clamped >= 201) {
            grapStage = "STAGE_I";
            grapAdvisoryEn = "GRAP Stage I (Poor): Anti-smog dust control active; avoid open garbage burning.";
            grapAdvisoryHi = "GRAP चरण I (खराब): धूल नियंत्रण लागू; खुले में कचरा जलाने से बचें।";
        } else {
            grapStage = "NORMAL";
            grapAdvisoryEn = "No GRAP emergency curbs active. Standard urban clean-air vigilance.";
            grapAdvisoryHi = "कोई GRAP प्रतिबंध सक्रिय नहीं। सामान्य स्वच्छ वायु सावधानी रखें।";
        }

        String windowEn;
        String windowHi;
        if (inversionSpike || clamped >= 350) {
            windowEn = "Best outdoor window: 1:30 PM – 3:00 PM (Brief Solar Mixing)";
            windowHi = "बाहर जाने का सबसे सही समय: दोपहर 1:30 – 3:00 बजे";
        } else if (clamped >= 201) {
            windowEn = "Best outdoor window: 1:00 PM – 3:30 PM";
            windowHi = "बाहर जाने का सबसे सही समय: दोपहर 1:00 – 3:30 बजे";
        } else {
            windowEn = "Best outdoor window: 11:00 AM – 4:30 PM";
            windowHi = "बाहर जाने का सबसे सही समय: सुबह 11:00 – शाम 4:30 बजे";
        }

        return new CpcbStatusDto(
                clamped,
                category,
                categoryHi,
                colorHex,
                textColorHex,
                verdictEn,
                verdictHi,
                windowEn,
                windowHi,
                trafficLight,
                grapStage,
                grapAdvisoryEn,
                grapAdvisoryHi
        );
    }

    public List<HourlyForecastDto> build12HourForecast(int baseAqi, boolean inversionSpike) {
        int startHour = LocalTime.now(IST).getHour();
        List<HourlyForecastDto> list = new ArrayList<>();

        for (int i = 0; i < 12; i++) {
            int hour = (startHour + i) % 24;
            double factor;
            String trigger;

            // Indian winter thermal inversion physics: dips midday (12-16), spikes morning (6-9) & evening (19-23)
            if (hour >= 12 && hour <= 15) {
                factor = 0.68;
                trigger = "Afternoon solar mixing";
            } else if (hour >= 19 || hour <= 1) {
                factor = inversionSpike ? 1.32 : 1.18;
                trigger = "Evening thermal inversion";
            } else if (hour >= 6 && hour <= 9) {
                factor = 1.15;
                trigger = "Morning inversion & rush hour";
            } else {
                factor = 0.94;
                trigger = "Moderate boundary layer";
            }

            if (inversionSpike && i >= 1 && i <= 4) {
                factor = Math.max(factor, 1.35);
                trigger = "Predicted Smog Inversion Spike";
            }

            int predicted = Math.max(25, Math.min(495, (int) Math.round(baseAqi * factor)));
            CpcbStatusDto s = evaluateStatus(predicted, "ALL", inversionSpike);

            String label = String.format("%02d:00", hour);
            list.add(new HourlyForecastDto(
                    label,
                    hour,
                    predicted,
                    s.category(),
                    s.colorHex(),
                    s.trafficLight(),
                    trigger
            ));
        }
        return list;
    }

    /**
     * Official CPCB NAQI inverse interpolation for PM2.5 (24-hr avg, ug/m3):
     * 0-50 -> 0-30, 51-100 -> 30-60, 101-200 -> 60-90, 201-300 -> 90-120, 301-400 -> 120-250, 401-500 -> 250-380.
     */
    public double estimatePm25ForAqi(int aqi) {
        return interpolateConcentration(aqi, new double[][]{
                {0, 50, 0, 30},
                {50, 100, 30, 60},
                {100, 200, 60, 90},
                {200, 300, 90, 120},
                {300, 400, 120, 250},
                {400, 500, 250, 380}
        });
    }

    /**
     * Official CPCB NAQI inverse interpolation for PM10 (24-hr avg, ug/m3):
     * 0-50 -> 0-50, 51-100 -> 50-100, 101-200 -> 100-250, 201-300 -> 250-350, 301-400 -> 350-430, 401-500 -> 430-550.
     */
    public double estimatePm10ForAqi(int aqi) {
        return interpolateConcentration(aqi, new double[][]{
                {0, 50, 0, 50},
                {50, 100, 50, 100},
                {100, 200, 100, 250},
                {200, 300, 250, 350},
                {300, 400, 350, 430},
                {400, 500, 430, 550}
        });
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
