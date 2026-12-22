package com.meterline.tokentrim.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class PostgresUrlEnvironmentPostProcessorTest {

    @Test
    void convertsPostgresSchemeAndDecodesCredentials() {
        Map<String, Object> result = PostgresUrlEnvironmentPostProcessor.normalizeDatasourceUrl(
                "postgres://neon_user:s3cr%40t%23pass@ep-green-meadow.us-east-2.aws.neon.tech:5432/tokentrim?sslmode=require"
        );

        assertEquals(
                "jdbc:postgresql://ep-green-meadow.us-east-2.aws.neon.tech:5432/tokentrim?sslmode=require",
                result.get("spring.datasource.url")
        );
        assertEquals("neon_user", result.get("spring.datasource.username"));
        assertEquals("s3cr@t#pass", result.get("spring.datasource.password"));
    }

    @Test
    void convertsPostgresqlSchemeWithoutExplicitPort() {
        Map<String, Object> result = PostgresUrlEnvironmentPostProcessor.normalizeDatasourceUrl(
                "postgresql://render_user:pw123@dpg-123.oregon-postgres.render.com/tokentrim_db"
        );

        assertEquals(
                "jdbc:postgresql://dpg-123.oregon-postgres.render.com/tokentrim_db",
                result.get("spring.datasource.url")
        );
        assertEquals("render_user", result.get("spring.datasource.username"));
        assertEquals("pw123", result.get("spring.datasource.password"));
    }

    @Test
    void leavesJdbcAndH2UrlsUntouched() {
        assertTrue(PostgresUrlEnvironmentPostProcessor.normalizeDatasourceUrl(
                "jdbc:postgresql://localhost:5432/tokentrim"
        ).isEmpty());
        assertTrue(PostgresUrlEnvironmentPostProcessor.normalizeDatasourceUrl(
                "jdbc:h2:mem:tokentrim_test;MODE=PostgreSQL"
        ).isEmpty());
    }
}
