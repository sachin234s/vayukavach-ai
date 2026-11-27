package com.vayukavach.security;

import com.vayukavach.config.CacheConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Per-IP Caffeine rate limiter protecting free-tier GenAI quotas.
 */
@Service
public class RateLimitService {

    private final CacheManager cacheManager;
    private final int maxRequestsPerMinute;

    public RateLimitService(
            CacheManager cacheManager,
            @Value("${app.genai.rate-limit-per-minute:20}") int maxRequestsPerMinute) {
        this.cacheManager = cacheManager;
        this.maxRequestsPerMinute = maxRequestsPerMinute;
    }

    public boolean tryConsume(String clientKey) {
        Cache cache = cacheManager.getCache(CacheConfig.CACHE_RATE_LIMIT);
        if (cache == null) {
            return true;
        }
        String key = "rl:" + (clientKey == null ? "unknown" : clientKey);
        AtomicInteger counter = cache.get(key, AtomicInteger::new);
        if (counter == null) {
            counter = new AtomicInteger(0);
            cache.put(key, counter);
        }
        return counter.incrementAndGet() <= maxRequestsPerMinute;
    }
}
