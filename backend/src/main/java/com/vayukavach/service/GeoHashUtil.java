package com.vayukavach.service;

import org.springframework.stereotype.Service;

/**
 * DPDP-Compliant Spatial Utility:
 * - Snaps raw GPS coordinates to a ~300m grid before any database persistence.
 * - Computes bounding box & Haversine distances + heading alignment in-memory.
 */
@Service
public class GeoHashUtil {

    // 0.0027 deg latitude ~ 300 meters
    private static final double GRID_STEP_DEG = 0.0027;
    private static final double EARTH_RADIUS_KM = 6371.0;

    public record SnappedGrid(String gridId, double fuzzedLat, double fuzzedLon) {}

    public SnappedGrid snapTo300mGrid(String cityKey, double lat, double lon) {
        long latBucket = Math.round(lat / GRID_STEP_DEG);
        long lonBucket = Math.round(lon / GRID_STEP_DEG);
        double fuzzedLat = Math.round(latBucket * GRID_STEP_DEG * 1000.0) / 1000.0;
        double fuzzedLon = Math.round(lonBucket * GRID_STEP_DEG * 1000.0) / 1000.0;

        String prefix = switch (cityKey == null ? "IND" : cityKey.toUpperCase()) {
            case "DELHI" -> "DEL";
            case "BENGALURU" -> "BLR";
            case "MUMBAI" -> "MUM";
            case "KOLKATA" -> "CCU";
            case "PUNE" -> "PNQ";
            default -> "IND";
        };
        String gridId = String.format("%s_%04d_%04d", prefix, Math.abs(latBucket) % 10000, Math.abs(lonBucket) % 10000);
        return new SnappedGrid(gridId, fuzzedLat, fuzzedLon);
    }

    public double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }

    public double bearingDeg(double lat1, double lon1, double lat2, double lon2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dLon = Math.toRadians(lon2 - lon1);
        double y = Math.sin(dLon) * Math.cos(phi2);
        double x = Math.cos(phi1) * Math.sin(phi2)
                - Math.sin(phi1) * Math.cos(phi2) * Math.cos(dLon);
        return (Math.toDegrees(Math.atan2(y, x)) + 360.0) % 360.0;
    }

    public boolean isAheadAlongHeading(double userLat, double userLon, double headingDeg, double targetLat, double targetLon) {
        double bearing = bearingDeg(userLat, userLon, targetLat, targetLon);
        double diff = Math.abs(bearing - headingDeg);
        if (diff > 180) {
            diff = 360 - diff;
        }
        return diff <= 85.0; // Wide forward cone
    }

    public double[] boundingBox(double lat, double lon, double radiusKm) {
        double latDelta = radiusKm / 111.0;
        double lonDelta = radiusKm / (111.0 * Math.max(0.2, Math.cos(Math.toRadians(lat))));
        return new double[]{
                lat - latDelta,
                lat + latDelta,
                lon - lonDelta,
                lon + lonDelta
        };
    }
}
