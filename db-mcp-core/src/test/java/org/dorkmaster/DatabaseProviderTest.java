package org.dorkmaster;

import org.dorkmaster.provider.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseProviderTest {

    private DatabaseConfig config(String type) {
        return new DatabaseConfig(type, null, 0, "", "", "", "", false);
    }

    private void assertCoreProvider(JdbcProvider p, String type, int port, String user, String db) {
        assertEquals(type, p.type());
        assertEquals(port, p.defaultPort());
        assertEquals(user, p.defaultUser());
        assertEquals(db, p.defaultDatabase());
        assertFalse(p.driverClass().isBlank());
        assertNotNull(p.listTablesQuery("test"));
        assertNotNull(p.describeTableQuery("test", "mytable"));
        assertNotNull(p.versionQuery());
    }

    @Test
    void testMysqlProvider() {
        assertCoreProvider(new MysqlProvider(), "mysql", 3306, "root", "mysql");
    }

    @Test
    void testMariaDBProvider() {
        MariaDBProvider p = new MariaDBProvider();
        assertEquals("mariadb", p.type());
        assertEquals(3306, p.defaultPort());
        assertEquals("root", p.defaultUser());
        assertEquals("mysql", p.defaultDatabase());
        assertEquals("org.mariadb.jdbc.Driver", p.driverClass());
        assertTrue(p.jdbcUrl("localhost", 3306, "test", null).contains("jdbc:mariadb://"));
    }

    @Test
    void testPostgresProvider() {
        PostgresProvider p = new PostgresProvider();
        assertEquals("postgres", p.type());
        assertTrue(p.aliases().contains("postgresql"));
        assertEquals(5432, p.defaultPort());
        assertEquals("postgres", p.defaultUser());
        assertEquals("postgres", p.defaultDatabase());
        assertEquals("public", p.defaultSchema());
    }

    @Test
    void testMssqlProvider() {
        MssqlProvider p = new MssqlProvider();
        assertEquals("mssql", p.type());
        assertTrue(p.aliases().contains("sqlserver"));
        assertEquals(1433, p.defaultPort());
        assertEquals("sa", p.defaultUser());
        assertEquals("master", p.defaultDatabase());
        assertEquals("dbo", p.defaultSchema());
    }

    @Test
    void testH2Provider() {
        H2Provider p = new H2Provider();
        assertEquals("h2", p.type());
        assertEquals(9092, p.defaultPort());
        assertEquals("sa", p.defaultUser());
        assertEquals("test", p.defaultDatabase());
        assertEquals("PUBLIC", p.defaultSchema());
    }

    @Test
    void testSqliteProvider() {
        SqliteProvider p = new SqliteProvider();
        assertEquals("sqlite", p.type());
        assertEquals(0, p.defaultPort());
        assertEquals("", p.defaultUser());
        assertEquals(":memory:", p.defaultDatabase());
        assertEquals("jdbc:sqlite:/data/test.db", p.jdbcUrl("", 0, "/data/test.db", null));
    }

    @Test
    void testCockroachDbProvider() {
        CockroachDbProvider p = new CockroachDbProvider();
        assertEquals("cockroachdb", p.type());
        assertEquals(26257, p.defaultPort());
        assertEquals("root", p.defaultUser());
        assertEquals("defaultdb", p.defaultDatabase());
        assertEquals("public", p.defaultSchema());
        assertEquals("org.postgresql.Driver", p.driverClass());
    }

    @Test
    void testSingleStoreProvider() {
        SingleStoreProvider p = new SingleStoreProvider();
        assertEquals("singlestore", p.type());
        assertEquals(3306, p.defaultPort());
        assertEquals("root", p.defaultUser());
        assertEquals("singlestore", p.defaultDatabase());
        assertEquals("com.mysql.cj.jdbc.Driver", p.driverClass());
        assertTrue(p.jdbcUrl("localhost", 3306, "test", null).contains("jdbc:mysql://"));
    }
}
