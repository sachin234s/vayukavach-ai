package com.vayukavach.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;

/**
 * In-memory ephemeral Caffeine cache (zero paid Redis dependency).
 * Holds ephemeral GPS movement vectors (5-min TTL) so raw GPS trails never touch PostgreSQL.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String CACHE_GPS_VECTORS = "gpsVectors";
    public static final String CACHE_AQI_TELEMETRY = "aqiTelemetry";
    public static final String CACHE_RATE_LIMIT = "rateLimitBucket";
    public static final String CACHE_SANITIZED_PROMPTS = "sanitizedPrompts";
    public static final String CACHE_WEATHER = "weatherCache";

    @Bean
    public CacheManager cacheManager() {
        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(List.of(
                new CaffeineCache(CACHE_GPS_VECTORS,
                        Caffeine.newBuilder()
                                .maximumSize(1000)
                                .expireAfterWrite(Duration.ofMinutes(5))
                                .build()),
                new CaffeineCache(CACHE_AQI_TELEMETRY,
                        Caffeine.newBuilder()
                                .maximumSize(200)
                                .expireAfterWrite(Duration.ofMinutes(3))
                                .build()),
                new CaffeineCache(CACHE_RATE_LIMIT,
                        Caffeine.newBuilder()
                                .maximumSize(2000)
                                .expireAfterWrite(Duration.ofMinutes(1))
                                .build()),
                new CaffeineCache(CACHE_SANITIZED_PROMPTS,
                        Caffeine.newBuilder()
                                .maximumSize(500)
                                .expireAfterWrite(Duration.ofMinutes(30))
                                .build()),
                new CaffeineCache(CACHE_WEATHER,
                        Caffeine.newBuilder()
                                .maximumSize(300)
                                .expireAfterWrite(Duration.ofMinutes(5))
                                .build())
        ));
        return manager;
    }
}
