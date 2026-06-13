package org.dorkmaster.provider;

import org.dorkmaster.DatabaseConfig;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ByoProviderTest {

    @Test
    void typeIsByo() {
        ByoProvider provider = new ByoProvider();
        assertEquals("byo", provider.type());
    }

    @Test
    void aliases() {
        ByoProvider provider = new ByoProvider();
        assertTrue(provider.aliases().contains("bring your own"));
        assertTrue(provider.aliases().contains("generic"));
    }

    @Test
    void defaultPortIsZero() {
        assertEquals(0, new ByoProvider().defaultPort());
    }

    @Test
    void defaultUserIsEmpty() {
        assertEquals("", new ByoProvider().defaultUser());
    }

    @Test
    void defaultDatabaseIsEmpty() {
        assertEquals("", new ByoProvider().defaultDatabase());
    }

    @Test
    void listTablesThrows() {
        SQLException thrown = assertThrows(SQLException.class, () -> new ByoProvider().listTables());
        assertTrue(thrown.getMessage().contains("does not support listing tables"));
    }

    @Test
    void describeTableThrows() {
        SQLException thrown = assertThrows(SQLException.class, () -> new ByoProvider().describeTable("foo"));
        assertTrue(thrown.getMessage().contains("does not support describing tables"));
    }

    @Test
    void listDatabasesReturnsEmpty() throws Exception {
        assertTrue(new ByoProvider().listDatabases().isEmpty());
    }

    @Test
    void listTablesQueryThrows() {
        assertThrows(UnsupportedOperationException.class, () -> new ByoProvider().listTablesQuery(null));
    }

    @Test
    void describeTableQueryThrows() {
        assertThrows(UnsupportedOperationException.class, () -> new ByoProvider().describeTableQuery(null, "foo"));
    }

    @Test
    void driverClassThrowsWithoutEnv() {
        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> new ByoProvider().driverClass());
        assertTrue(thrown.getMessage().contains("DB_DRIVER_CLASS"));
    }

    @Test
    void jdbcUrlThrowsWithoutEnv() {
        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> new ByoProvider().jdbcUrl("localhost", 0, "test", ""));
        assertTrue(thrown.getMessage().contains("DB_JDBC_URL"));
    }

    @Test
    void supportsIntrospectionReturnsFalse() {
        assertFalse(new ByoProvider().supportsIntrospection());
    }

    @Test
    void getDatabaseInfoReturnsBasicInfo() throws Exception {
        ByoProvider provider = new ByoProvider();
        provider.initialize(new DatabaseConfig("byo", "myhost", 9999, "mydb", "admin", "secret", "", false));
        Map<String, Object> info = provider.getDatabaseInfo();
        assertEquals("byo", info.get("type"));
        assertEquals("myhost", info.get("host"));
        assertEquals(9999, info.get("port"));
        assertEquals("mydb", info.get("database"));
        assertEquals("admin", info.get("user"));
    }

    @Test
    void getDatabaseInfoReturnsDefaultsWhenUninitialized() throws Exception {
        ByoProvider provider = new ByoProvider();
        Map<String, Object> info = provider.getDatabaseInfo();
        assertEquals("byo", info.get("type"));
        assertEquals("", info.get("host"));
        assertEquals(0, info.get("port"));
        assertEquals("", info.get("database"));
        assertEquals("", info.get("user"));
    }
}
