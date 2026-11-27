package com.vayukavach.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Translates Render/Neon/Supabase/Railway DATABASE_URL (postgres:// or postgresql://)
 * into Spring Boot JDBC properties automatically, and falls back to embedded H2
 * (PostgreSQL compatibility mode) when DATABASE_URL is absent for zero-config local runs.
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (environment.getProperty("spring.datasource.url") != null
                && !environment.getProperty("spring.datasource.url", "").isBlank()) {
            return;
        }

        String rawUrl = environment.getProperty("DATABASE_URL");
        Map<String, Object> props = new HashMap<>();

        if (rawUrl != null && !rawUrl.isBlank()) {
            if (rawUrl.startsWith("jdbc:")) {
                props.put("spring.datasource.url", rawUrl);
            } else {
                String normalized = rawUrl.replaceFirst("^postgres://", "postgresql://");
                try {
                    URI uri = URI.create(normalized);
                    String host = uri.getHost();
                    int port = uri.getPort() > 0 ? uri.getPort() : 5432;
                    String path = uri.getPath();
                    String query = uri.getQuery();
                    String jdbcUrl = "jdbc:postgresql://" + host + ":" + port + path
                            + (query != null && !query.isBlank() ? "?" + query : "");
                    props.put("spring.datasource.url", jdbcUrl);

                    String userInfo = uri.getRawUserInfo();
                    if (userInfo != null && !userInfo.isBlank()) {
                        String[] parts = userInfo.split(":", 2);
                        props.put("spring.datasource.username", URLDecoder.decode(parts[0], StandardCharsets.UTF_8));
                        if (parts.length > 1) {
                            props.put("spring.datasource.password", URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
                        }
                    }
                    props.put("spring.datasource.driver-class-name", "org.postgresql.Driver");
                } catch (IllegalArgumentException ignored) {
                    props.put("spring.datasource.url", rawUrl);
                }
            }
        } else {
            // Zero-cost local / offline fallback: H2 in PostgreSQL compatibility mode
            props.put("spring.datasource.url",
                    "jdbc:h2:mem:vayukavach;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
            props.put("spring.datasource.driver-class-name", "org.h2.Driver");
            props.put("spring.datasource.username", "sa");
            props.put("spring.datasource.password", "");
        }

        environment.getPropertySources().addFirst(new MapPropertySource("vayuDatabaseUrlProps", props));
    }
}
