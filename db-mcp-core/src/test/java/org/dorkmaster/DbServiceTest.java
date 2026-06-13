package org.dorkmaster;

import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DbServiceTest {

    @Test
    void testLookupKnownType() {
        DatabaseProvider p = PluginLoader.getProvider("postgres");
        assertNotNull(p);
        assertEquals("postgres", p.type());
    }

    @Test
    void testLookupAlias() {
        DatabaseProvider p = PluginLoader.getProvider("postgresql");
        assertNotNull(p);
        assertEquals("postgres", p.type());
    }

    @Test
    void testLookupUnknownType() {
        assertThrows(IllegalArgumentException.class, () -> PluginLoader.getProvider("nonexistent"));
    }

    @Test
    void testDbServiceWithConfig() throws SQLException {
        DatabaseConfig config = new DatabaseConfig("h2", "localhost", 9092, "test", "sa", "", "PUBLIC", false);
        DbService service = new DbService(config);
        assertNotNull(service);
        assertEquals("h2", service.type());
        assertEquals("test", service.database());
    }

    @Test
    void testDbServiceWithDefaults() throws SQLException {
        DatabaseConfig config = new DatabaseConfig("mysql", null, 0, "", "", "", "", false);
        DbService service = new DbService(config);
        assertEquals("mysql", service.type());
        assertEquals(3306, service.port());
        assertEquals("mysql", service.database());
        assertEquals("root", service.user());
    }

    @Test
    void testDbServiceWithMockProvider() throws SQLException {
        DatabaseProvider mock = new DatabaseProvider() {
            @Override public String type() { return "mock"; }
            @Override public int defaultPort() { return 1234; }
            @Override public String defaultUser() { return "u"; }
            @Override public String defaultDatabase() { return "d"; }
            @Override public void initialize(DatabaseConfig c) {}
            @Override public List<Map<String, Object>> listTables() { return List.of(); }
            @Override public List<Map<String, Object>> describeTable(String t) { return List.of(); }
            @Override public Map<String, Object> runQuery(String s, List<Object> p) {
                Map<String, Object> r = new java.util.LinkedHashMap<>();
                r.put("columns", List.of());
                r.put("rows", List.of());
                r.put("rowCount", 0);
                r.put("durationMs", 0.0);
                return r;
            }
            @Override public Map<String, Object> getDatabaseInfo() {
                Map<String, Object> i = new java.util.LinkedHashMap<>();
                i.put("type", "mock");
                return i;
            }
        };

        DbService service = new DbService(mock);
        assertNotNull(service.runQuery("SELECT 1", List.of()));
        assertEquals(0, service.listTables().size());
        assertTrue(service.supportsIntrospection());
    }

    @Test
    void testSupportsIntrospectionDefaultIsTrue() {
        DatabaseProvider p = PluginLoader.getProvider("h2");
        assertTrue(p.supportsIntrospection());
    }
}
