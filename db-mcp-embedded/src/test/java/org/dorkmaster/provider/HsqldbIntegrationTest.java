package org.dorkmaster.provider;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.*;

import static org.junit.jupiter.api.Assertions.*;

class HsqldbIntegrationTest {

    private static final String DB_URL = "jdbc:hsqldb:mem:test_db";

    @BeforeAll
    static void setUp() throws Exception {
        try (Connection conn = DriverManager.getConnection(DB_URL, "sa", "")) {
            conn.createStatement().execute(
                "CREATE TABLE test_table (id INT IDENTITY PRIMARY KEY, name VARCHAR(100), email VARCHAR(200))");
            conn.createStatement().execute("INSERT INTO test_table (name, email) VALUES ('Alice', 'alice@test.com')");
            conn.createStatement().execute("INSERT INTO test_table (name, email) VALUES ('Bob', 'bob@test.com')");
        }
    }

    @AfterAll
    static void tearDown() throws Exception {
        try (Connection conn = DriverManager.getConnection(DB_URL, "sa", "")) {
            conn.createStatement().execute("SHUTDOWN");
        }
    }

    @Test
    void queryTable() throws Exception {
        try (Connection conn = DriverManager.getConnection(DB_URL, "sa", "");
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM test_table ORDER BY id")) {

            assertTrue(rs.next());
            assertEquals("Alice", rs.getString("name"));
            assertTrue(rs.next());
            assertEquals("Bob", rs.getString("name"));
            assertFalse(rs.next());
        }
    }

    @Test
    void listTables() throws Exception {
        try (Connection conn = DriverManager.getConnection(DB_URL, "sa", "");
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(
                "SELECT TABLE_NAME AS name FROM information_schema.SYSTEM_TABLES " +
                "WHERE TABLE_SCHEM = 'PUBLIC' AND TABLE_TYPE = 'TABLE' ORDER BY TABLE_NAME")) {

            assertTrue(rs.next());
            assertEquals("TEST_TABLE", rs.getString("name"));
        }
    }

    @Test
    void describeTable() throws Exception {
        try (Connection conn = DriverManager.getConnection(DB_URL, "sa", "");
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(
                "SELECT COLUMN_NAME AS name, TYPE_NAME AS type " +
                "FROM information_schema.SYSTEM_COLUMNS " +
                "WHERE TABLE_SCHEM = 'PUBLIC' AND TABLE_NAME = 'TEST_TABLE' " +
                "ORDER BY ORDINAL_POSITION")) {

            assertTrue(rs.next());
            assertEquals("ID", rs.getString("name"));
            assertTrue(rs.next());
            assertEquals("NAME", rs.getString("name"));
            assertTrue(rs.next());
            assertEquals("EMAIL", rs.getString("name"));
            assertFalse(rs.next());
        }
    }

    @Test
    void version() throws Exception {
        try (Connection conn = DriverManager.getConnection(DB_URL, "sa", "");
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT 1 AS v FROM (VALUES(1))")) {

            assertTrue(rs.next());
            assertNotNull(rs.getString("v"));
        }
    }

    @Test
    void providerListTablesQuery() throws Exception {
        HsqldbProvider provider = new HsqldbProvider();
        JdbcProvider.QueryInfo qi = provider.listTablesQuery("PUBLIC");

        try (Connection conn = DriverManager.getConnection(DB_URL, "sa", "");
             PreparedStatement stmt = conn.prepareStatement(qi.sql())) {
            for (int i = 0; i < qi.params().size(); i++) {
                stmt.setObject(i + 1, qi.params().get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                assertTrue(rs.next());
                assertEquals("TEST_TABLE", rs.getString("name"));
            }
        }
    }

    @Test
    void providerDescribeTableQuery() throws Exception {
        HsqldbProvider provider = new HsqldbProvider();
        JdbcProvider.QueryInfo qi = provider.describeTableQuery("PUBLIC", "TEST_TABLE");

        try (Connection conn = DriverManager.getConnection(DB_URL, "sa", "");
             PreparedStatement stmt = conn.prepareStatement(qi.sql())) {
            for (int i = 0; i < qi.params().size(); i++) {
                stmt.setObject(i + 1, qi.params().get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                int count = 0;
                while (rs.next()) {
                    assertNotNull(rs.getString("name"));
                    count++;
                }
                assertEquals(3, count);
            }
        }
    }
}
