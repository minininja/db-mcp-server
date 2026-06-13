package org.dorkmaster;

import org.junit.jupiter.api.Test;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseConfigTest {

    @Test
    void testDefaults() {
        DatabaseConfig config = DatabaseConfig.fromMap(Map.of());
        assertEquals("postgres", config.type());
        assertEquals("localhost", config.host());
        assertEquals(0, config.port());
        assertEquals("", config.database());
        assertEquals("", config.user());
        assertEquals("", config.password());
        assertEquals("", config.schema());
        assertFalse(config.dangerous());
    }

    @Test
    void testExplicitValues() {
        DatabaseConfig config = DatabaseConfig.fromMap(Map.of(
            "DB_TYPE", "mysql",
            "DB_HOST", "db.example.com",
            "DB_PORT", "3307",
            "DB_NAME", "mydb",
            "DB_USER", "user1",
            "DB_PASSWORD", "pass1",
            "DB_SCHEMA", "myschema",
            "DB_DANGEROUS", "true"
        ));
        assertEquals("mysql", config.type());
        assertEquals("db.example.com", config.host());
        assertEquals(3307, config.port());
        assertEquals("mydb", config.database());
        assertEquals("user1", config.user());
        assertEquals("pass1", config.password());
        assertEquals("myschema", config.schema());
        assertTrue(config.dangerous());
    }

    @Test
    void testWithProviderDefaults() {
        DatabaseConfig raw = new DatabaseConfig("mysql", null, 0, "", "", "", "", false);
        DatabaseProvider p = PluginLoader.getProvider("mysql");
        DatabaseConfig filled = raw.withProviderDefaults(p);
        assertEquals("mysql", filled.type());
        assertEquals("localhost", filled.host());
        assertEquals(3306, filled.port());
        assertEquals("mysql", filled.database());
        assertEquals("root", filled.user());
    }
}
