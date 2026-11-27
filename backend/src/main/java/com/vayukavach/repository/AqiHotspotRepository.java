package com.vayukavach.repository;

import com.vayukavach.domain.AqiHotspot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface AqiHotspotRepository extends JpaRepository<AqiHotspot, Long> {

    @Query("""
            SELECT h FROM AqiHotspot h
            WHERE h.cityKey = :cityKey
              AND (h.expiresAt IS NULL OR h.expiresAt > :now)
            ORDER BY h.isHazardPin ASC, h.id ASC
            """)
    List<AqiHotspot> findActiveByCityKey(@Param("cityKey") String cityKey, @Param("now") Instant now);

    /**
     * Indexed bounding-box pre-filter + pure SQL Haversine distance query.
     * Works on every free Postgres provider (Neon / Supabase / Render) and H2 without PostGIS.
     */
    @Query(value = """
            SELECT * FROM aqi_hotspots h
            WHERE h.lat BETWEEN :minLat AND :maxLat
              AND h.lon BETWEEN :minLon AND :maxLon
              AND (h.expires_at IS NULL OR h.expires_at > :now)
              AND (
                6371.0 * ACOS(
                  LEAST(1.0, GREATEST(-1.0,
                    COS(RADIANS(:lat)) * COS(RADIANS(h.lat)) * COS(RADIANS(h.lon) - RADIANS(:lon))
                    + SIN(RADIANS(:lat)) * SIN(RADIANS(h.lat))
                  ))
                )
              ) <= :radiusKm
            ORDER BY h.aqi DESC
            """, nativeQuery = true)
    List<AqiHotspot> findHotspotsWithinRadius(
            @Param("lat") double lat,
            @Param("lon") double lon,
            @Param("minLat") double minLat,
            @Param("maxLat") double maxLat,
            @Param("minLon") double minLon,
            @Param("maxLon") double maxLon,
            @Param("radiusKm") double radiusKm,
            @Param("now") Instant now
    );

    @Modifying
    @Query("DELETE FROM AqiHotspot h WHERE h.isHazardPin = TRUE AND h.expiresAt IS NOT NULL AND h.expiresAt < :now")
    int deleteExpiredHazardPins(@Param("now") Instant now);
}
