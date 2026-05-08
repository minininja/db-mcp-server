package org.dorkmaster;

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
    void fromStringThrowsForUnknown() {
        assertThrows(IllegalArgumentException.class, () -> DatabaseType.fromString("sqlite"));
    }

    @Test
    void defaultPort() {
        assertEquals(3306, DatabaseType.MYSQL.defaultPort());
        assertEquals(3306, DatabaseType.MARIADB.defaultPort());
        assertEquals(5432, DatabaseType.POSTGRES.defaultPort());
    }

    @Test
    void defaultUser() {
        assertEquals("root", DatabaseType.MYSQL.defaultUser());
        assertEquals("root", DatabaseType.MARIADB.defaultUser());
        assertEquals("postgres", DatabaseType.POSTGRES.defaultUser());
    }

    @Test
    void defaultDatabase() {
        assertEquals("mysql", DatabaseType.MYSQL.defaultDatabase());
        assertEquals("mysql", DatabaseType.MARIADB.defaultDatabase());
        assertEquals("postgres", DatabaseType.POSTGRES.defaultDatabase());
    }

    @Test
    void driverClass() {
        assertEquals("com.mysql.cj.jdbc.Driver", DatabaseType.MYSQL.driverClass());
        assertEquals("org.mariadb.jdbc.Driver", DatabaseType.MARIADB.driverClass());
        assertEquals("org.postgresql.Driver", DatabaseType.POSTGRES.driverClass());
    }

    @Test
    void jdbcUrl() {
        assertEquals("jdbc:mysql://myhost:3306/mydb", DatabaseType.MYSQL.jdbcUrl("myhost", 3306, "mydb"));
        assertEquals("jdbc:mariadb://myhost:3307/mydb", DatabaseType.MARIADB.jdbcUrl("myhost", 3307, "mydb"));
        assertEquals("jdbc:postgresql://myhost:5432/mydb", DatabaseType.POSTGRES.jdbcUrl("myhost", 5432, "mydb"));
    }
}
