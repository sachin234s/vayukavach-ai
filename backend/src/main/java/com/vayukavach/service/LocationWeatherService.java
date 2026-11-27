package com.vayukavach.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vayukavach.config.CacheConfig;
import com.vayukavach.dto.DashboardDtos.LocationSearchResultDto;
import com.vayukavach.dto.DashboardDtos.WeatherDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Keyless location search and live weather lookup powered by Open-Meteo with deterministic Indian seasonal fallback.
 */
@Service
public class LocationWeatherService {

    private static final Logger log = LoggerFactory.getLogger(LocationWeatherService.class);

    private record WmoCondition(String en, String hi, String iconKey) {}

    private static final List<LocationSearchResultDto> CURATED_INDIAN_LOCATIONS = List.of(
            new LocationSearchResultDto("Anand Vihar ISBT, Delhi", "Delhi-NCR • Industrial & Traffic Hotspot", "DELHI", 28.6469, 77.3164, 386),
            new LocationSearchResultDto("Dwarka Sector 8, New Delhi", "Delhi-NCR • Residential Zone", "DELHI", 28.5677, 77.0695, 294),
            new LocationSearchResultDto("Gurugram Cyber City, Haryana", "Delhi-NCR • Expressway Corridor", "DELHI", 28.4950, 77.0895, 312),
            new LocationSearchResultDto("Noida Sector 62, UP", "Delhi-NCR • NH-24 Belt", "DELHI", 28.6279, 77.3649, 342),
            new LocationSearchResultDto("Silk Board Junction, Bengaluru", "Karnataka • Outer Ring Road", "BENGALURU", 12.9177, 77.6238, 178),
            new LocationSearchResultDto("Indiranagar 100ft Rd, Bengaluru", "Karnataka • East Bengaluru", "BENGALURU", 12.9784, 77.6408, 114),
            new LocationSearchResultDto("Kengeri Satellite Town, Bengaluru", "Karnataka • West Corridor", "BENGALURU", 12.9077, 77.4820, 92),
            new LocationSearchResultDto("Bandra Kurla Complex (BKC), Mumbai", "Maharashtra • Financial Hub", "MUMBAI", 19.0653, 72.8681, 214),
            new LocationSearchResultDto("Andheri West, Mumbai", "Maharashtra • Western Suburbs", "MUMBAI", 19.1363, 72.8277, 196),
            new LocationSearchResultDto("Ballygunge, Kolkata", "West Bengal • South Kolkata", "KOLKATA", 22.5305, 88.3639, 276),
            new LocationSearchResultDto("Salt Lake Sector V, Kolkata", "West Bengal • East IT Hub", "KOLKATA", 22.5726, 88.4310, 232),
            new LocationSearchResultDto("Shivajinagar / JM Road, Pune", "Maharashtra • Central Pune", "PUNE", 18.5308, 73.8475, 162),
            new LocationSearchResultDto("Hinjewadi Phase 2, Pune", "Maharashtra • IT & Construction Belt", "PUNE", 18.5913, 73.7185, 258)
    );

    private final RestClient weatherClient;
    private final RestClient geocodeClient;
    private final ObjectMapper objectMapper;
    private final CacheManager cacheManager;
    private final GeoHashUtil geoHashUtil;

    public LocationWeatherService(
            ObjectMapper objectMapper,
            CacheManager cacheManager,
            GeoHashUtil geoHashUtil) {
        this.objectMapper = objectMapper;
        this.cacheManager = cacheManager;
        this.geoHashUtil = geoHashUtil;

        SimpleClientHttpRequestFactory reqFactory = new SimpleClientHttpRequestFactory();
        reqFactory.setConnectTimeout(2500);
        reqFactory.setReadTimeout(2500);

        this.weatherClient = RestClient.builder()
                .baseUrl("https://api.open-meteo.com")
                .requestFactory(reqFactory)
                .build();
        this.geocodeClient = RestClient.builder()
                .baseUrl("https://geocoding-api.open-meteo.com")
                .requestFactory(reqFactory)
                .build();
    }

    /**
     * Resolves the closest Indian city preset for arbitrary coordinates using Haversine distance.
     */
    public String inferNearestCityKey(double lat, double lon) {
        return CURATED_INDIAN_LOCATIONS.stream()
                .min(Comparator.comparingDouble(loc -> geoHashUtil.haversineKm(lat, lon, loc.lat(), loc.lon())))
                .map(LocationSearchResultDto::cityKey)
                .orElse("DELHI");
    }

    /**
     * Fetches live Open-Meteo current weather with Caffeine caching and seasonal fallback.
     */
    public WeatherDto getCurrentWeather(String cityKey, double lat, double lon, int aqi) {
        String cacheKey = String.format(Locale.US, "%.2f_%.2f_%s", lat, lon, cityKey);
        Cache cache = cacheManager.getCache(CacheConfig.CACHE_WEATHER);
        if (cache != null) {
            WeatherDto cached = cache.get(cacheKey, WeatherDto.class);
            if (cached != null) {
                return cached;
            }
        }

        WeatherDto live = tryFetchOpenMeteoWeather(lat, lon, aqi);
        WeatherDto result = live != null ? live : buildSeasonalFallbackWeather(cityKey, aqi);
        if (cache != null) {
            cache.put(cacheKey, result);
        }
        return result;
    }

    /**
     * Searches curated Indian localities first and supplements results from Open-Meteo geocoding.
     */
    public List<LocationSearchResultDto> searchLocations(String query) {
        String q = query == null ? "" : query.trim();
        if (q.isBlank()) {
            return CURATED_INDIAN_LOCATIONS.subList(0, 6);
        }
        String lower = q.toLowerCase(Locale.ROOT);
        List<LocationSearchResultDto> results = new ArrayList<>();
        for (LocationSearchResultDto loc : CURATED_INDIAN_LOCATIONS) {
            if (loc.label().toLowerCase(Locale.ROOT).contains(lower)
                    || loc.subLabel().toLowerCase(Locale.ROOT).contains(lower)
                    || loc.cityKey().toLowerCase(Locale.ROOT).contains(lower)) {
                results.add(loc);
            }
        }
        appendOpenMeteoMatches(q, results);
        return results.stream().limit(8).toList();
    }

    private WeatherDto tryFetchOpenMeteoWeather(double lat, double lon, int aqi) {
        try {
            String json = weatherClient.get()
                    .uri("/v1/forecast?latitude={lat}&longitude={lon}&current=temperature_2m,relative_humidity_2m,apparent_temperature,wind_speed_10m,wind_direction_10m,weather_code&timezone=Asia%2FKolkata",
                            lat, lon)
                    .retrieve()
                    .body(String.class);
            JsonNode current = objectMapper.readTree(json).path("current");
            if (current.isMissingNode()) {
                return null;
            }

            double temp = current.path("temperature_2m").asDouble(22.0);
            double feels = current.path("apparent_temperature").asDouble(temp);
            int humidity = current.path("relative_humidity_2m").asInt(58);
            double wind = current.path("wind_speed_10m").asDouble(6.5);
            int windDeg = current.path("wind_direction_10m").asInt(290);
            int wmo = current.path("weather_code").asInt(2);

            String inversionRisk = (wind < 8.0 && aqi >= 200) ? "HIGH" : (wind < 13.0 ? "MODERATE" : "LOW");
            double visibilityKm = aqi > 320 ? 1.4 : (aqi > 200 ? 3.2 : 7.5);
            WmoCondition desc = describeWmoCondition(wmo, aqi);

            return new WeatherDto(
                    Math.round(temp * 10.0) / 10.0,
                    Math.round(feels * 10.0) / 10.0,
                    humidity,
                    Math.round(wind * 10.0) / 10.0,
                    compassDirection(windDeg),
                    desc.en(),
                    desc.hi(),
                    desc.iconKey(),
                    inversionRisk,
                    visibilityKm,
                    "06:51 AM",
                    "05:27 PM",
                    "OPEN_METEO_LIVE"
            );
        } catch (Exception ex) {
            log.debug("Open-Meteo weather lookup unavailable for ({}, {}), using seasonal model: {}",
                    lat, lon, ex.getMessage());
            return null;
        }
    }

    private void appendOpenMeteoMatches(String query, List<LocationSearchResultDto> results) {
        try {
            String raw = geocodeClient.get()
                    .uri("/v1/search?name={name}&count=5&language=en&format=json", query)
                    .retrieve()
                    .body(String.class);
            JsonNode arr = objectMapper.readTree(raw).path("results");
            if (!arr.isArray()) {
                return;
            }
            for (JsonNode n : arr) {
                String name = n.path("name").asText();
                String admin1 = n.path("admin1").asText("");
                String country = n.path("country").asText("");
                double lat = n.path("latitude").asDouble();
                double lon = n.path("longitude").asDouble();
                String cityKey = inferNearestCityKey(lat, lon);
                String label = name + (admin1.isBlank() ? "" : ", " + admin1);
                boolean duplicate = results.stream()
                        .anyMatch(r -> geoHashUtil.haversineKm(r.lat(), r.lon(), lat, lon) < 3.0);
                if (!duplicate) {
                    results.add(new LocationSearchResultDto(
                            label, country.isBlank() ? "Live Geo Search" : country, cityKey, lat, lon, null));
                }
            }
        } catch (Exception ex) {
            log.debug("Open-Meteo geocoding offline for query '{}'; returning curated Indian localities: {}",
                    query, ex.getMessage());
        }
    }

    private WeatherDto buildSeasonalFallbackWeather(String cityKey, int aqi) {
        return switch (cityKey == null ? "DELHI" : cityKey.toUpperCase()) {
            case "BENGALURU" -> new WeatherDto(23.4, 23.1, 61, 11.8, "ESE", "Pleasant Breeze", "सुहावनी हवा", "cloud", "LOW", 8.2, "06:24 AM", "05:51 PM", "INDIAN_SEASONAL_SIMULATOR");
            case "MUMBAI" -> new WeatherDto(29.8, 32.4, 72, 13.5, "WNW", "Coastal Haze", "तटीय धुंध", "haze", "MODERATE", 4.6, "06:52 AM", "06:01 PM", "INDIAN_SEASONAL_SIMULATOR");
            case "KOLKATA" -> new WeatherDto(24.6, 25.5, 76, 5.8, "N", "Evening Mist & Smog", "शाम की धुंध और स्मॉग", "fog", "HIGH", 2.4, "05:56 AM", "04:51 PM", "INDIAN_SEASONAL_SIMULATOR");
            case "PUNE" -> new WeatherDto(24.1, 23.8, 54, 10.4, "W", "Crisp Winter Sun", "हल्की सर्द धूप", "sun", "LOW", 7.8, "06:48 AM", "05:57 PM", "INDIAN_SEASONAL_SIMULATOR");
            default -> new WeatherDto(17.8, 17.2, 68, 4.6, "NW", aqi > 300 ? "Dense Winter Smog" : "Thermal Haze", aqi > 300 ? "घना सर्दी का स्मॉग" : "सर्द धुंध", "haze", "HIGH", aqi > 300 ? 1.5 : 3.4, "06:53 AM", "05:25 PM", "INDIAN_SEASONAL_SIMULATOR");
        };
    }

    private String compassDirection(int deg) {
        String[] dirs = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        return dirs[(int) Math.round(((deg % 360) / 45.0)) % 8];
    }

    private WmoCondition describeWmoCondition(int wmo, int aqi) {
        if (aqi >= 301) return new WmoCondition("Severe Urban Smog", "घना स्मॉग", "haze");
        if (aqi >= 201) return new WmoCondition("Haze & Smog", "धुंध और स्मॉग", "haze");
        if (wmo == 0 || wmo == 1) return new WmoCondition("Clear Sky", "साफ़ आसमान", "sun");
        if (wmo == 2 || wmo == 3) return new WmoCondition("Partly Cloudy", "आंशिक बादल", "cloud");
        if (wmo >= 45 && wmo <= 48) return new WmoCondition("Winter Fog / Mist", "सर्द कोहरा", "fog");
        if (wmo >= 51 && wmo <= 67) return new WmoCondition("Light Rain", "हल्की बारिश", "cloud");
        return new WmoCondition("Mild Haze", "हल्की धुंध", "cloud");
    }
}
