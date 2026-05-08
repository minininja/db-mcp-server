package org.dorkmaster;

import org.dorkmaster.provider.DatabaseProvider;
import org.dorkmaster.provider.MysqlProvider;
import org.junit.jupiter.api.*;
import java.sql.*;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class DbServiceTest {

    private static final String H2_URL = "jdbc:h2:mem:dbtest;MODE=MySQL;DB_CLOSE_DELAY=-1";

    private DbService dbService;

    @BeforeEach
    void setUp() throws Exception {
        try (Connection conn = DriverManager.getConnection(H2_URL, "sa", "");
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS test_users (" +
                    "id INT PRIMARY KEY, " +
                    "email VARCHAR(100), " +
                    "name VARCHAR(200), " +
                    "created_at TIMESTAMP)");
            stmt.execute("DELETE FROM test_users");
            stmt.execute("INSERT INTO test_users VALUES (1, 'alice@test.com', 'Alice', '2024-01-15')");
            stmt.execute("INSERT INTO test_users VALUES (2, 'bob@test.com', 'Bob', '2024-06-20')");
        }

        DatabaseConfig config = new DatabaseConfig(
                DatabaseType.MYSQL, "localhost", 3306, "PUBLIC", "sa", "");

        DatabaseProvider h2Provider = new MysqlProvider() {
            @Override
            public QueryInfo listTablesQuery(String schema) {
                return query("SELECT TABLE_NAME AS name, '' AS comment FROM information_schema.TABLES WHERE TABLE_SCHEMA = ? ORDER BY TABLE_NAME", schema);
            }

            @Override
            public QueryInfo describeTableQuery(String schema, String tableName) {
                return query("SELECT COLUMN_NAME AS name, DATA_TYPE AS type, IS_NULLABLE AS nullable, COLUMN_DEFAULT AS default_value, '' AS `key`, '' AS extra, '' AS comment FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? ORDER BY ORDINAL_POSITION", schema, tableName);
            }

            @Override
            protected Connection getConnection() throws SQLException {
                return DriverManager.getConnection(H2_URL, "sa", "");
            }
        };
        h2Provider.initialize(config);

        dbService = new DbService(h2Provider);
    }

    @AfterEach
    void tearDown() throws Exception {
        try (Connection conn = DriverManager.getConnection(H2_URL, "sa", "");
             Statement stmt = conn.createStatement()) {
            stmt.execute("DROP TABLE IF EXISTS test_users");
        }
    }

    @Test
    void listTablesReturnsTables() throws Exception {
        var tables = dbService.listTables();
        boolean found = tables.stream().anyMatch(t ->
                t.get("name").toString().equalsIgnoreCase("test_users"));
        assertTrue(found, "Expected test_users to be listed");
    }

    @Test
    void describeTableReturnsColumns() throws Exception {
        var columns = dbService.describeTable("TEST_USERS");
        assertFalse(columns.isEmpty(), "Expected at least one column");
        boolean found = columns.stream().anyMatch(c ->
                c.get("name").toString().equalsIgnoreCase("id"));
        assertTrue(found, "Expected id column");
    }

    @Test
    void runQueryReturnsResults() throws Exception {
        Map<String, Object> result = dbService.runQuery("SELECT * FROM test_users ORDER BY id", null);
        assertEquals(2, result.get("rowCount"));
        assertNotNull(result.get("columns"));
        assertNotNull(result.get("rows"));
        assertNotNull(result.get("durationMs"));
    }

    @Test
    void runQueryWithParams() throws Exception {
        Map<String, Object> result = dbService.runQuery(
                "SELECT * FROM test_users WHERE id = ?", List.of(1));
        assertEquals(1, result.get("rowCount"));
    }

    @Test
    void runQueryRejectsDelete() {
        SQLException ex = assertThrows(SQLException.class, () ->
                dbService.runQuery("DELETE FROM test_users", null));
        assertTrue(ex.getMessage().contains("read-only"));
    }

    @Test
    void runQueryRejectsInsert() {
        SQLException ex = assertThrows(SQLException.class, () ->
                dbService.runQuery("INSERT INTO test_users VALUES (3, 'c@t.com', 'C', '2024-01-01')", null));
        assertTrue(ex.getMessage().contains("read-only"));
    }

    @Test
    void runQueryRejectsUpdate() {
        SQLException ex = assertThrows(SQLException.class, () ->
                dbService.runQuery("UPDATE test_users SET name = 'X' WHERE id = 1", null));
        assertTrue(ex.getMessage().contains("read-only"));
    }

    @Test
    void runQueryRejectsDrop() {
        SQLException ex = assertThrows(SQLException.class, () ->
                dbService.runQuery("DROP TABLE test_users", null));
        assertTrue(ex.getMessage().contains("read-only"));
    }

    @Test
    void runQueryRejectsCreate() {
        SQLException ex = assertThrows(SQLException.class, () ->
                dbService.runQuery("CREATE TABLE x (id INT)", null));
        assertTrue(ex.getMessage().contains("read-only"));
    }

    @Test
    void runQueryRejectsAlter() {
        SQLException ex = assertThrows(SQLException.class, () ->
                dbService.runQuery("ALTER TABLE test_users ADD COLUMN x INT", null));
        assertTrue(ex.getMessage().contains("read-only"));
    }

    @Test
    void runQueryAllowsSelect() throws Exception {
        Map<String, Object> result = dbService.runQuery("SELECT 1 AS val", null);
        assertEquals(1, result.get("rowCount"));
    }

    @Test
    void runQueryAllowsWith() throws Exception {
        Map<String, Object> result = dbService.runQuery("WITH cte AS (SELECT 1 AS v) SELECT * FROM cte", null);
        assertEquals(1, result.get("rowCount"));
    }

    @Test
    void runQueryHandlesEmptyResult() throws Exception {
        Map<String, Object> result = dbService.runQuery(
                "SELECT * FROM test_users WHERE id = 999", null);
        assertEquals(0, result.get("rowCount"));
    }

    @Test
    void getDatabaseInfo() throws Exception {
        Map<String, Object> info = dbService.getDatabaseInfo();
        assertEquals("mysql", info.get("type"));
        assertEquals("localhost", info.get("host"));
        assertEquals(3306, info.get("port"));
        assertEquals("PUBLIC", info.get("database"));
        assertEquals("sa", info.get("user"));
        assertNotNull(info.get("version"));
    }
}
