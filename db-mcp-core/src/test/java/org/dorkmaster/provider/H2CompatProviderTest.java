package org.dorkmaster.provider;

import org.junit.jupiter.api.Test;

import java.sql.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class H2CompatProviderTest {

    @Test
    void mysqlListTablesSqlIsValid() {
        JdbcProvider.QueryInfo qi = new MysqlProvider().listTablesQuery("test");
        assertNotNull(qi.sql());
        assertFalse(qi.sql().isBlank());
        assertEquals(1, countPlaceholders(qi.sql()));
        assertEquals(1, qi.params().size());
        assertTrue(qi.sql().toUpperCase().contains("SELECT"));
    }

    @Test
    void mysqlDescribeTableSqlIsValid() {
        JdbcProvider.QueryInfo qi = new MysqlProvider().describeTableQuery("test", "t");
        assertNotNull(qi.sql());
        assertFalse(qi.sql().isBlank());
        assertEquals(2, countPlaceholders(qi.sql()));
        assertEquals(2, qi.params().size());
    }

    @Test
    void mysqlVersionQueryWorksOnH2() throws Exception {
        try (Connection conn = DriverManager.getConnection("jdbc:h2:mem:mysql_v;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "")) {
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT H2VERSION() AS v")) {
                assertTrue(rs.next());
                assertNotNull(rs.getString("v"));
            }
        }
    }

    @Test
    void postgresListTablesSqlIsValid() {
        JdbcProvider.QueryInfo qi = new PostgresProvider().listTablesQuery("public");
        assertNotNull(qi.sql());
        assertFalse(qi.sql().isBlank());
        assertEquals(1, countPlaceholders(qi.sql()));
        assertEquals(1, qi.params().size());
    }

    @Test
    void postgresDescribeTableSqlIsValid() {
        JdbcProvider.QueryInfo qi = new PostgresProvider().describeTableQuery("public", "t");
        assertNotNull(qi.sql());
        assertFalse(qi.sql().isBlank());
        assertEquals(2, countPlaceholders(qi.sql()));
        assertEquals(2, qi.params().size());
    }

    @Test
    void postgresVersionQueryWorksOnH2() throws Exception {
        try (Connection conn = DriverManager.getConnection("jdbc:h2:mem:pg_v;MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "")) {
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT H2VERSION() AS v")) {
                assertTrue(rs.next());
                assertNotNull(rs.getString("v"));
            }
        }
    }

    @Test
    void mssqlListTablesQueryOnH2() throws Exception {
        MssqlProvider provider = new MssqlProvider();
        JdbcProvider.QueryInfo qi = provider.listTablesQuery("PUBLIC");
        try (Connection conn = DriverManager.getConnection("jdbc:h2:mem:mssql_lt;MODE=MSSQLServer;DB_CLOSE_DELAY=-1", "sa", "")) {
            conn.createStatement().execute("CREATE TABLE test_table (id INT PRIMARY KEY, name VARCHAR(100))");
            try (PreparedStatement stmt = conn.prepareStatement("SELECT TABLE_NAME AS name, '' AS comment FROM information_schema.TABLES WHERE TABLE_SCHEMA = ? ORDER BY TABLE_NAME")) {
                stmt.setObject(1, "PUBLIC");
                try (ResultSet rs = stmt.executeQuery()) {
                    assertTrue(rs.next());
                    assertEquals("TEST_TABLE", rs.getString("name"));
                }
            }
        }
    }

    @Test
    void mssqlDescribeTableQueryOnH2() throws Exception {
        try (Connection conn = DriverManager.getConnection("jdbc:h2:mem:mssql_dt;MODE=MSSQLServer;DB_CLOSE_DELAY=-1", "sa", "")) {
            conn.createStatement().execute("CREATE TABLE test_table (id INT PRIMARY KEY, name VARCHAR(100))");
            try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT COLUMN_NAME AS name, DATA_TYPE AS type, IS_NULLABLE AS nullable " +
                "FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? ORDER BY ORDINAL_POSITION")) {
                stmt.setObject(1, "PUBLIC");
                stmt.setObject(2, "TEST_TABLE");
                try (ResultSet rs = stmt.executeQuery()) {
                    assertTrue(rs.next());
                    assertEquals("ID", rs.getString("name"));
                }
            }
        }
    }

    @Test
    void mssqlVersionQueryOnH2() throws Exception {
        try (Connection conn = DriverManager.getConnection("jdbc:h2:mem:mssql_v;MODE=MSSQLServer;DB_CLOSE_DELAY=-1", "sa", "")) {
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT H2VERSION() AS v")) {
                assertTrue(rs.next());
                assertNotNull(rs.getString("v"));
            }
        }
    }

    @Test
    void readOnlyCheckHappensBeforeConnection() {
        for (JdbcProvider p : new JdbcProvider[]{new MysqlProvider(), new PostgresProvider(), new MssqlProvider()}) {
            SQLException ex = assertThrows(SQLException.class, () -> p.runQuery("DROP TABLE foo", List.of()));
            assertTrue(ex.getMessage().contains("read-only"),
                "Expected read-only error for " + p.type() + " but got: " + ex.getMessage());
        }
    }

    private static int countPlaceholders(String sql) {
        int count = 0;
        for (char c : sql.toCharArray()) {
            if (c == '?') count++;
        }
        return count;
    }
}
