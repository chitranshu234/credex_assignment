package com.meterline.tokentrim.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Normalizes cloud Postgres URIs (postgres:// or postgresql:// from Neon, Supabase, Render, Railway)
 * into Spring Boot JDBC URLs and extracts embedded credentials before DataSource initialization.
 */
public class PostgresUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {

    static final String PROPERTY_SOURCE_NAME = "tokentrimNormalizedDatasource";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String configuredUrl = environment.getProperty("spring.datasource.url");
        if (configuredUrl == null || configuredUrl.isBlank()) {
            return;
        }
        Map<String, Object> overrides = normalizeDatasourceUrl(configuredUrl.trim());
        if (!overrides.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME, overrides));
        }
    }

    static Map<String, Object> normalizeDatasourceUrl(String rawUrl) {
        if (rawUrl == null || (!rawUrl.startsWith("postgres://") && !rawUrl.startsWith("postgresql://"))) {
            return Map.of();
        }
        URI uri = URI.create(rawUrl);
        if (uri.getHost() == null) {
            return Map.of();
        }

        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(uri.getHost());
        if (uri.getPort() > 0) {
            jdbc.append(":").append(uri.getPort());
        }
        if (uri.getRawPath() != null && !uri.getRawPath().isEmpty()) {
            jdbc.append(uri.getRawPath());
        }
        if (uri.getRawQuery() != null && !uri.getRawQuery().isEmpty()) {
            jdbc.append("?").append(uri.getRawQuery());
        }

        Map<String, Object> result = new HashMap<>();
        result.put("spring.datasource.url", jdbc.toString());

        String userInfo = uri.getRawUserInfo();
        if (userInfo != null && !userInfo.isEmpty()) {
            int colon = userInfo.indexOf(':');
            if (colon >= 0) {
                result.put("spring.datasource.username", decode(userInfo.substring(0, colon)));
                result.put("spring.datasource.password", decode(userInfo.substring(colon + 1)));
            } else {
                result.put("spring.datasource.username", decode(userInfo));
            }
        }
        return result;
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }
}
