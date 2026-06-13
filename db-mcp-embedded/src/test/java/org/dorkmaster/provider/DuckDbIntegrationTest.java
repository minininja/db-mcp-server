package org.dorkmaster.provider;

import org.junit.jupiter.api.Test;

import java.sql.*;

import static org.junit.jupiter.api.Assertions.*;

class DuckDbIntegrationTest {

    private static final String DB_URL = "jdbc:duckdb:";

    @Test
    void createTableAndQuery() throws Exception {
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            conn.createStatement().execute("CREATE TABLE test_table (id INTEGER, name VARCHAR, email VARCHAR)");
            conn.createStatement().execute("INSERT INTO test_table VALUES (1, 'Alice', 'alice@test.com')");
            conn.createStatement().execute("INSERT INTO test_table VALUES (2, 'Bob', 'bob@test.com')");

            try (ResultSet rs = conn.createStatement().executeQuery("SELECT * FROM test_table ORDER BY id")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt("id"));
                assertEquals("Alice", rs.getString("name"));
                assertTrue(rs.next());
                assertEquals(2, rs.getInt("id"));
                assertEquals("Bob", rs.getString("name"));
                assertFalse(rs.next());
            }
        }
    }

    @Test
    void listTables() throws Exception {
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            conn.createStatement().execute("CREATE TABLE t1 (id INTEGER)");
            conn.createStatement().execute("CREATE TABLE t2 (id INTEGER)");

            try (ResultSet rs = conn.createStatement().executeQuery(
                    "SELECT table_name AS name FROM information_schema.tables WHERE table_schema = 'main' ORDER BY table_name")) {
                assertTrue(rs.next());
                assertEquals("t1", rs.getString("name"));
                assertTrue(rs.next());
                assertEquals("t2", rs.getString("name"));
                assertFalse(rs.next());
            }
        }
    }

    @Test
    void describeTable() throws Exception {
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            conn.createStatement().execute("CREATE TABLE t1 (id INTEGER PRIMARY KEY, name VARCHAR(100) NOT NULL, score DOUBLE DEFAULT 0.0)");

            try (ResultSet rs = conn.createStatement().executeQuery(
                    "SELECT column_name AS name, data_type AS type, is_nullable " +
                    "FROM information_schema.columns WHERE table_schema = 'main' AND table_name = 't1' " +
                    "ORDER BY ordinal_position")) {
                assertTrue(rs.next());
                assertEquals("id", rs.getString("name"));
                assertTrue(rs.next());
                assertEquals("name", rs.getString("name"));
                assertTrue(rs.next());
                assertEquals("score", rs.getString("name"));
                assertFalse(rs.next());
            }
        }
    }

    @Test
    void version() throws Exception {
        try (Connection conn = DriverManager.getConnection(DB_URL);
             ResultSet rs = conn.createStatement().executeQuery("SELECT version() AS v")) {
            assertTrue(rs.next());
            assertNotNull(rs.getString("v"));
        }
    }

    @Test
    void providerListTablesQueryMatchesSchema() throws Exception {
        DuckDbProvider provider = new DuckDbProvider();
        JdbcProvider.QueryInfo qi = provider.listTablesQuery("main");

        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            conn.createStatement().execute("CREATE TABLE my_table (id INTEGER)");

            try (PreparedStatement stmt = conn.prepareStatement(qi.sql())) {
                for (int i = 0; i < qi.params().size(); i++) {
                    stmt.setObject(i + 1, qi.params().get(i));
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    assertTrue(rs.next());
                    assertEquals("my_table", rs.getString("name"));
                }
            }
        }
    }

    @Test
    void providerDescribeTableQueryMatchesSchema() throws Exception {
        DuckDbProvider provider = new DuckDbProvider();
        JdbcProvider.QueryInfo qi = provider.describeTableQuery("main", "my_table");

        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            conn.createStatement().execute("CREATE TABLE my_table (id INTEGER, label VARCHAR)");

            try (PreparedStatement stmt = conn.prepareStatement(qi.sql())) {
                for (int i = 0; i < qi.params().size(); i++) {
                    stmt.setObject(i + 1, qi.params().get(i));
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    int count = 0;
                    while (rs.next()) {
                        assertNotNull(rs.getString("name"));
                        assertNotNull(rs.getString("type"));
                        count++;
                    }
                    assertEquals(2, count);
                }
            }
        }
    }
}
