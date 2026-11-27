package com.vayukavach.service;

import java.util.List;
import java.util.Map;

/**
 * Canonical catalog of Indian city presets and display labels.
 */
public final class CityCatalog {

    public record CitySeed(String key, String name, String zoneLabel, double lat, double lon, int fallbackAqi) {}

    public static final List<CitySeed> PRESETS = List.of(
            new CitySeed("DELHI", "Delhi", "Anand Vihar ISBT", 28.6469, 77.3164, 386),
            new CitySeed("BENGALURU", "Bengaluru", "Silk Board / Kengeri", 12.9177, 77.6238, 178),
            new CitySeed("MUMBAI", "Mumbai", "BKC", 19.0653, 72.8681, 214),
            new CitySeed("KOLKATA", "Kolkata", "Ballygunge", 22.5305, 88.3639, 276),
            new CitySeed("PUNE", "Pune", "Shivajinagar", 18.5308, 73.8475, 162)
    );

    private static final Map<String, String> DISPLAY_NAMES = Map.of(
            "DELHI", "Delhi (Anand Vihar)",
            "BENGALURU", "Bengaluru (Silk Board)",
            "MUMBAI", "Mumbai (BKC)",
            "KOLKATA", "Kolkata (Ballygunge)",
            "PUNE", "Pune (Shivajinagar)"
    );

    private CityCatalog() {}

    /**
     * Resolves a human-friendly display label for a canonical city key.
     */
    public static String displayName(String cityKey) {
        if (cityKey == null || cityKey.isBlank()) {
            return "DELHI";
        }
        return DISPLAY_NAMES.getOrDefault(cityKey.toUpperCase(), cityKey);
    }
}
