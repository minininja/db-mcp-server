package org.dorkmaster;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class DatabaseConfigTest {

    @Test
    void fromMapDefaultsToPostgres() {
        DatabaseConfig cfg = DatabaseConfig.fromMap(Map.of());
        assertEquals(DatabaseType.POSTGRES, cfg.type());
        assertEquals("localhost", cfg.host());
        assertEquals(5432, cfg.port());
        assertEquals("postgres", cfg.database());
        assertEquals("postgres", cfg.user());
        assertEquals("", cfg.password());
    }

    @Test
    void fromMapDefaultsToMysql() {
        DatabaseConfig cfg = DatabaseConfig.fromMap(Map.of("DB_TYPE", "mysql"));
        assertEquals(DatabaseType.MYSQL, cfg.type());
        assertEquals("localhost", cfg.host());
        assertEquals(3306, cfg.port());
        assertEquals("mysql", cfg.database());
        assertEquals("root", cfg.user());
    }

    @Test
    void fromMapDefaultsToMariadb() {
        DatabaseConfig cfg = DatabaseConfig.fromMap(Map.of("DB_TYPE", "mariadb"));
        assertEquals(DatabaseType.MARIADB, cfg.type());
        assertEquals(3306, cfg.port());
        assertEquals("mysql", cfg.database());
        assertEquals("root", cfg.user());
    }

    @Test
    void fromMapOverridesAll() {
        DatabaseConfig cfg = DatabaseConfig.fromMap(Map.of(
            "DB_TYPE", "postgres",
            "DB_HOST", "db.example.com",
            "DB_PORT", "7777",
            "DB_NAME", "analytics",
            "DB_USER", "analyst",
            "DB_PASSWORD", "s3cret"
        ));
        assertEquals(DatabaseType.POSTGRES, cfg.type());
        assertEquals("db.example.com", cfg.host());
        assertEquals(7777, cfg.port());
        assertEquals("analytics", cfg.database());
        assertEquals("analyst", cfg.user());
        assertEquals("s3cret", cfg.password());
    }

    @Test
    void fromMapIgnoresInvalidPort() {
        DatabaseConfig cfg = DatabaseConfig.fromMap(Map.of("DB_PORT", "not-a-number"));
        assertEquals(5432, cfg.port());
    }

    @Test
    void fromMapIgnoresBlankPort() {
        DatabaseConfig cfg = DatabaseConfig.fromMap(Map.of("DB_PORT", "  "));
        assertEquals(5432, cfg.port());
    }

    @Test
    void fromMapThrowsForUnsupportedType() {
        assertThrows(IllegalArgumentException.class, () ->
            DatabaseConfig.fromMap(Map.of("DB_TYPE", "unsupportedDb")));
    }

    @Test
    void jdbcUrl() {
        DatabaseConfig cfg = new DatabaseConfig(DatabaseType.MYSQL, "host", 3306, "db", "u", "p");
        assertEquals("jdbc:mysql://host:3306/db", cfg.jdbcUrl());
    }

    @Test
    void driverClass() {
        DatabaseConfig cfg = new DatabaseConfig(DatabaseType.POSTGRES, "host", 5432, "db", "u", "p");
        assertEquals("org.postgresql.Driver", cfg.driverClass());
    }
}
