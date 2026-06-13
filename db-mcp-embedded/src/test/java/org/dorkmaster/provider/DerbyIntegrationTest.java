package org.dorkmaster.provider;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.*;

import static org.junit.jupiter.api.Assertions.*;

class DerbyIntegrationTest {

    private static final String DB_URL = "jdbc:derby:memory:test_db;create=true";

    @BeforeAll
    static void setUp() throws Exception {
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            conn.createStatement().execute(
                "CREATE TABLE test_table (id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, name VARCHAR(100), email VARCHAR(200))");
            conn.createStatement().execute("INSERT INTO test_table (name, email) VALUES ('Alice', 'alice@test.com')");
            conn.createStatement().execute("INSERT INTO test_table (name, email) VALUES ('Bob', 'bob@test.com')");
        }
    }

    @AfterAll
    static void tearDown() throws Exception {
        try {
            DriverManager.getConnection("jdbc:derby:memory:test_db;drop=true");
        } catch (SQLException e) {
            if (!"08006".equals(e.getSQLState())) {
                throw e;
            }
        }
    }

    @Test
    void queryTable() throws Exception {
        try (Connection conn = DriverManager.getConnection(DB_URL);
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
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(
                "SELECT TABLENAME AS name FROM SYS.SYSTABLES t, SYS.SYSSCHEMAS s " +
                "WHERE t.SCHEMAID = s.SCHEMAID AND s.SCHEMANAME = 'APP' ORDER BY TABLENAME")) {

            assertTrue(rs.next());
            assertEquals("TEST_TABLE", rs.getString("name"));
        }
    }

    @Test
    void describeTable() throws Exception {
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(
                "SELECT COLUMNNAME AS name FROM SYS.SYSCOLUMNS c, SYS.SYSTABLES t, SYS.SYSSCHEMAS s " +
                "WHERE c.REFERENCEID = t.TABLEID AND t.SCHEMAID = s.SCHEMAID " +
                "AND s.SCHEMANAME = 'APP' AND t.TABLENAME = 'TEST_TABLE' " +
                "ORDER BY COLUMNNUMBER")) {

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
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("VALUES (1)")) {

            assertTrue(rs.next());
            assertNotNull(rs.getString(1));
        }
    }

    @Test
    void providerListTablesQuery() throws Exception {
        DerbyProvider provider = new DerbyProvider();
        JdbcProvider.QueryInfo qi = provider.listTablesQuery("APP");

        try (Connection conn = DriverManager.getConnection(DB_URL);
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
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement stmt = conn.prepareStatement(
                "SELECT c.COLUMNNAME AS name FROM SYS.SYSCOLUMNS c, SYS.SYSTABLES t, SYS.SYSSCHEMAS s " +
                "WHERE c.REFERENCEID = t.TABLEID AND t.SCHEMAID = s.SCHEMAID " +
                "AND s.SCHEMANAME = ? AND t.TABLENAME = ? ORDER BY c.COLUMNNUMBER")) {
            stmt.setObject(1, "APP");
            stmt.setObject(2, "TEST_TABLE");
            try (ResultSet rs = stmt.executeQuery()) {
                assertTrue(rs.next());
                assertEquals("ID", rs.getString("name"));
                assertTrue(rs.next());
                assertEquals("NAME", rs.getString("name"));
                assertTrue(rs.next());
                assertEquals("EMAIL", rs.getString("name"));
                assertFalse(rs.next());
            }
        }
    }
}
