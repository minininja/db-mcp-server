package org.dorkmaster;

import org.dorkmaster.provider.CassandraProvider;
import org.dorkmaster.provider.DuckDbProvider;
import org.dorkmaster.provider.H2Provider;
import org.dorkmaster.provider.OracleProvider;
import org.dorkmaster.provider.SqliteProvider;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DatabaseTypeTest {

    @Test
    void fromStringReturnsPostgresForNull() {
        assertEquals(DatabaseType.POSTGRES, DatabaseType.fromString(null));
    }

    @Test
    void fromStringReturnsPostgresForBlank() {
        assertEquals(DatabaseType.POSTGRES, DatabaseType.fromString("  "));
    }

    @Test
    void fromStringParsesMysql() {
        assertEquals(DatabaseType.MYSQL, DatabaseType.fromString("mysql"));
        assertEquals(DatabaseType.MYSQL, DatabaseType.fromString("MYSQL"));
        assertEquals(DatabaseType.MYSQL, DatabaseType.fromString("MySql"));
    }

    @Test
    void fromStringParsesMariadb() {
        assertEquals(DatabaseType.MARIADB, DatabaseType.fromString("mariadb"));
        assertEquals(DatabaseType.MARIADB, DatabaseType.fromString("MARIADB"));
    }

    @Test
    void fromStringParsesPostgres() {
        assertEquals(DatabaseType.POSTGRES, DatabaseType.fromString("postgres"));
        assertEquals(DatabaseType.POSTGRES, DatabaseType.fromString("postgresql"));
        assertEquals(DatabaseType.POSTGRES, DatabaseType.fromString("pgsql"));
    }

    @Test
    void fromStringParsesH2() {
        assertEquals(DatabaseType.H2, DatabaseType.fromString("h2"));
        assertEquals(DatabaseType.H2, DatabaseType.fromString("H2"));
    }

    @Test
    void fromStringParsesOracle() {
        assertEquals(DatabaseType.ORACLE, DatabaseType.fromString("oracle"));
        assertEquals(DatabaseType.ORACLE, DatabaseType.fromString("ORACLE"));
    }

    @Test
    void fromStringParsesCassandra() {
        assertEquals(DatabaseType.CASSANDRA, DatabaseType.fromString("cassandra"));
        assertEquals(DatabaseType.CASSANDRA, DatabaseType.fromString("cql"));
        assertEquals(DatabaseType.CASSANDRA, DatabaseType.fromString("CASSANDRA"));
    }

    @Test
    void fromStringParsesSqlite() {
        assertEquals(DatabaseType.SQLITE, DatabaseType.fromString("sqlite"));
        assertEquals(DatabaseType.SQLITE, DatabaseType.fromString("sqlite3"));
        assertEquals(DatabaseType.SQLITE, DatabaseType.fromString("SQLITE"));
    }

    @Test
    void fromStringParsesDuckdb() {
        assertEquals(DatabaseType.DUCKDB, DatabaseType.fromString("duckdb"));
        assertEquals(DatabaseType.DUCKDB, DatabaseType.fromString("DUCKDB"));
    }

    @Test
    void fromStringThrowsForUnknown() {
        assertThrows(IllegalArgumentException.class, () -> DatabaseType.fromString("cockroach"));
    }

    @Test
    void defaultPort() {
        assertEquals(3306, DatabaseType.MYSQL.defaultPort());
        assertEquals(3306, DatabaseType.MARIADB.defaultPort());
        assertEquals(5432, DatabaseType.POSTGRES.defaultPort());
        assertEquals(9092, DatabaseType.H2.defaultPort());
        assertEquals(1521, DatabaseType.ORACLE.defaultPort());
        assertEquals(9042, DatabaseType.CASSANDRA.defaultPort());
        assertEquals(0, DatabaseType.SQLITE.defaultPort());
        assertEquals(0, DatabaseType.DUCKDB.defaultPort());
    }

    @Test
    void defaultUser() {
        assertEquals("root", DatabaseType.MYSQL.defaultUser());
        assertEquals("root", DatabaseType.MARIADB.defaultUser());
        assertEquals("postgres", DatabaseType.POSTGRES.defaultUser());
        assertEquals("sa", DatabaseType.H2.defaultUser());
        assertEquals("system", DatabaseType.ORACLE.defaultUser());
        assertEquals("cassandra", DatabaseType.CASSANDRA.defaultUser());
        assertEquals("", DatabaseType.SQLITE.defaultUser());
        assertEquals("", DatabaseType.DUCKDB.defaultUser());
    }

    @Test
    void defaultDatabase() {
        assertEquals("mysql", DatabaseType.MYSQL.defaultDatabase());
        assertEquals("mysql", DatabaseType.MARIADB.defaultDatabase());
        assertEquals("postgres", DatabaseType.POSTGRES.defaultDatabase());
        assertEquals("test", DatabaseType.H2.defaultDatabase());
        assertEquals("XE", DatabaseType.ORACLE.defaultDatabase());
        assertEquals("", DatabaseType.CASSANDRA.defaultDatabase());
        assertEquals(":memory:", DatabaseType.SQLITE.defaultDatabase());
        assertEquals(":memory:", DatabaseType.DUCKDB.defaultDatabase());
    }

    @Test
    void driverClass() {
        assertEquals("com.mysql.cj.jdbc.Driver", DatabaseType.MYSQL.driverClass());
        assertEquals("org.mariadb.jdbc.Driver", DatabaseType.MARIADB.driverClass());
        assertEquals("org.postgresql.Driver", DatabaseType.POSTGRES.driverClass());
        assertEquals("org.h2.Driver", DatabaseType.H2.driverClass());
        assertEquals("oracle.jdbc.OracleDriver", DatabaseType.ORACLE.driverClass());
        assertEquals("", DatabaseType.CASSANDRA.driverClass());
        assertEquals("org.sqlite.JDBC", DatabaseType.SQLITE.driverClass());
        assertEquals("org.duckdb.DuckDBDriver", DatabaseType.DUCKDB.driverClass());
    }

    @Test
    void providerReturnsCorrectType() {
        assertInstanceOf(H2Provider.class, DatabaseType.H2.provider());
        assertInstanceOf(OracleProvider.class, DatabaseType.ORACLE.provider());
        assertInstanceOf(CassandraProvider.class, DatabaseType.CASSANDRA.provider());
        assertInstanceOf(SqliteProvider.class, DatabaseType.SQLITE.provider());
        assertInstanceOf(DuckDbProvider.class, DatabaseType.DUCKDB.provider());
    }

    @Test
    void jdbcUrl() {
        assertEquals("jdbc:mysql://myhost:3306/mydb", DatabaseType.MYSQL.jdbcUrl("myhost", 3306, "mydb"));
        assertEquals("jdbc:mariadb://myhost:3307/mydb", DatabaseType.MARIADB.jdbcUrl("myhost", 3307, "mydb"));
        assertEquals("jdbc:postgresql://myhost:5432/mydb", DatabaseType.POSTGRES.jdbcUrl("myhost", 5432, "mydb"));
        assertEquals("jdbc:h2:tcp://myhost:9092/mydb", DatabaseType.H2.jdbcUrl("myhost", 9092, "mydb"));
        assertEquals("jdbc:oracle:thin:@myhost:1521:mydb", DatabaseType.ORACLE.jdbcUrl("myhost", 1521, "mydb"));
        assertEquals("", DatabaseType.CASSANDRA.jdbcUrl("myhost", 9042, "mykeyspace"));
        assertEquals("jdbc:sqlite:/data/mydb.db", DatabaseType.SQLITE.jdbcUrl("myhost", 0, "/data/mydb.db"));
        assertEquals("jdbc:duckdb:/data/mydb.db", DatabaseType.DUCKDB.jdbcUrl("myhost", 0, "/data/mydb.db"));
    }
}
