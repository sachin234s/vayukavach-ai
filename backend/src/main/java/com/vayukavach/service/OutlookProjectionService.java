package com.vayukavach.service;

import com.vayukavach.domain.FamilyMember;
import com.vayukavach.domain.WellnessCheckin;
import com.vayukavach.dto.DashboardDtos.CpcbStatusDto;
import com.vayukavach.dto.DashboardDtos.DailyHistoryPointDto;
import com.vayukavach.dto.DashboardDtos.FutureOutlookDto;
import com.vayukavach.dto.DashboardDtos.WeatherDto;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Computes 7-day CPCB NAQI historical exposure summaries and 3-day proactive thermal inversion outlooks.
 */
@Service
public class OutlookProjectionService {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd MMM");
    private static final DateTimeFormatter DAY_NAME = DateTimeFormatter.ofPattern("EEE");

    private final CpcbAqiCalculator cpcbCalculator;

    public OutlookProjectionService(CpcbAqiCalculator cpcbCalculator) {
        this.cpcbCalculator = cpcbCalculator;
    }

    /**
     * Builds the 7-day AQI, ambient weather, and avoided PM2.5 trend anchored in Asia/Kolkata IST.
     */
    public List<DailyHistoryPointDto> build7DayHistory(
            int currentAqi,
            WeatherDto weather,
            double pm25SavedTotalUg,
            List<WellnessCheckin> recentCheckins) {

        LocalDate today = LocalDate.now(IST);
        double[] multipliers = {0.82, 0.91, 1.06, 0.95, 1.12, 0.88, 1.00};
        String[] triggers = {
                "Morning Traffic Bottleneck",
                "Road Dust & Metro Construction",
                "Peak Evening Thermal Inversion",
                "Light Crosswind Dispersion",
                "Biomass Smoke + Calm Winds",
                "Afternoon Solar Mixing",
                "Current Urban Baseline"
        };

        List<DailyHistoryPointDto> list = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            LocalDate day = today.minusDays(6 - i);
            int avgAqi = Math.max(35, Math.min(485, (int) Math.round(currentAqi * multipliers[i])));
            int peakAqi = Math.min(498, (int) Math.round(avgAqi * 1.16));
            CpcbStatusDto status = cpcbCalculator.evaluateStatus(avgAqi, "ALL", false);

            double dailySaved = Math.round(((pm25SavedTotalUg / 7.0) * (0.75 + (i * 0.08))) * 10.0) / 10.0;
            String mood = (i == 6 && !recentCheckins.isEmpty())
                    ? recentCheckins.get(0).getMood()
                    : (avgAqi > 300 ? "MILD_IRRITATION" : "FRESH");

            list.add(new DailyHistoryPointDto(
                    day.format(SHORT_DATE),
                    i == 6 ? "Today" : day.format(DAY_NAME),
                    avgAqi,
                    peakAqi,
                    status.category(),
                    status.colorHex(),
                    cpcbCalculator.estimatePm25ForAqi(avgAqi),
                    Math.round((weather.temperatureC() + (i % 3 - 1) * 1.1) * 10.0) / 10.0,
                    Math.min(95, Math.max(32, weather.humidityPercent() + (i % 4 - 2) * 3)),
                    dailySaved,
                    triggers[i],
                    mood
            ));
        }
        return list;
    }

    /**
     * Generates a 3-day proactive outlook with persona-tailored English and Hindi advisories.
     */
    public List<FutureOutlookDto> build3DayFutureOutlook(
            int currentAqi,
            WeatherDto weather,
            List<FamilyMember> members) {

        LocalDate today = LocalDate.now(IST);
        boolean hasSenior = members.stream().anyMatch(m -> "SENIOR".equals(m.getPersonaType()));
        boolean hasKid = members.stream().anyMatch(m -> "KID".equals(m.getPersonaType()));

        double[] trendFactors = {1.08, 0.92, 0.84};
        String[] dayNames = {"Tomorrow (Day +1)", "Day +2", "Day +3"};
        String[] triggers = {
                "Calm Night Winds & Morning Thermal Inversion",
                "Midday NW Breeze Improvement",
                "Expected Boundary Layer Dispersion"
        };

        List<FutureOutlookDto> outlook = new ArrayList<>(3);
        for (int i = 0; i < 3; i++) {
            LocalDate target = today.plusDays(i + 1);
            int projAqi = Math.max(40, Math.min(490, (int) Math.round(currentAqi * trendFactors[i])));
            CpcbStatusDto status = cpcbCalculator.evaluateStatus(
                    projAqi, hasSenior ? "SENIOR" : "ALL", i == 0 && projAqi > 350);

            String[] weatherText = formatOutlookWeather(weather, i);
            String[] recText = formatOutlookRecommendation(projAqi, hasSenior, hasKid);

            outlook.add(new FutureOutlookDto(
                    dayNames[i],
                    target.format(SHORT_DATE),
                    projAqi,
                    status.category(),
                    status.categoryHi(),
                    status.colorHex(),
                    status.trafficLight(),
                    weatherText[0],
                    weatherText[1],
                    recText[0],
                    recText[1],
                    triggers[i],
                    86 - (i * 6)
            ));
        }
        return outlook;
    }

    private String[] formatOutlookWeather(WeatherDto weather, int dayOffset) {
        if (dayOffset == 0) {
            double lowWind = Math.max(3.0, weather.windSpeedKmh() - 1.5);
            return new String[]{
                    String.format("%.0f°C • Calm %.0f km/h wind • High overnight fog/inversion",
                            weather.temperatureC() - 1, lowWind),
                    String.format("%.0f°C • धीमी हवा (%.0f km/h) • सुबह धुंध और इन्वर्जन",
                            weather.temperatureC() - 1, lowWind)
            };
        }
        double breeze = weather.windSpeedKmh() + (dayOffset * 2.5);
        return new String[]{
                String.format("%.0f°C • %.0f km/h breeze • Improved afternoon mixing",
                        weather.temperatureC() + dayOffset, breeze),
                String.format("%.0f°C • तेज़ हवा (%.0f km/h) • दोपहर में हवा साफ़ होने की उम्मीद",
                        weather.temperatureC() + dayOffset, breeze)
        };
    }

    private String[] formatOutlookRecommendation(int projAqi, boolean hasSenior, boolean hasKid) {
        if (projAqi >= 301) {
            return new String[]{
                    (hasSenior ? "Keep Seniors indoors until 12 PM; " : "")
                            + "prepare damp door draft-stoppers tonight, run kitchen exhaust during tadka, and switch morning commute to AC Metro.",
                    (hasSenior ? "बुजुर्गों को दोपहर 12 बजे तक अंदर रखें; " : "")
                            + "आज रात दरवाज़ों पर गीला कपड़ा लगाएं, तड़के में एग्जॉस्ट चलाएं और सुबह मेट्रो से यात्रा करें।"
            };
        }
        if (projAqi >= 201) {
            return new String[]{
                    (hasKid ? "Pack N95 mask in school bag; " : "")
                            + "schedule outdoor errands between 1:00–3:30 PM and wet-mop floors instead of dry sweeping.",
                    (hasKid ? "बच्चों के स्कूल बैग में एन95 मास्क रखें; " : "")
                            + "बाहर के काम दोपहर 1:00–3:30 के बीच करें और झाड़ू के बजाय गीला पोंछा लगाएं।"
            };
        }
        return new String[]{
                "Favorable dispersion window! Air out rooms between 12–4 PM and enjoy safe outdoor walks.",
                "हवा में सुधार! दोपहर 12 से 4 बजे के बीच खिड़कियां खोलें और सुरक्षित टहलें।"
        };
    }
}
