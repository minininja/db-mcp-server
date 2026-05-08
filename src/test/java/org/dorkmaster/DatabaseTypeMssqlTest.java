package org.dorkmaster;

import org.dorkmaster.provider.MssqlProvider;
import org.dorkmaster.provider.MysqlProvider;
import org.dorkmaster.provider.PostgresProvider;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DatabaseTypeMssqlTest {

    @Test
    void fromStringParsesMssql() {
        assertEquals(DatabaseType.MSSQL, DatabaseType.fromString("mssql"));
        assertEquals(DatabaseType.MSSQL, DatabaseType.fromString("sqlserver"));
        assertEquals(DatabaseType.MSSQL, DatabaseType.fromString("sql_server"));
        assertEquals(DatabaseType.MSSQL, DatabaseType.fromString("Microsoft SQL Server"));
    }

    @Test
    void defaultPort() {
        assertEquals(1433, DatabaseType.MSSQL.defaultPort());
    }

    @Test
    void defaultUser() {
        assertEquals("sa", DatabaseType.MSSQL.defaultUser());
    }

    @Test
    void defaultDatabase() {
        assertEquals("master", DatabaseType.MSSQL.defaultDatabase());
    }

    @Test
    void driverClass() {
        assertEquals("com.microsoft.sqlserver.jdbc.SQLServerDriver", DatabaseType.MSSQL.driverClass());
    }

    @Test
    void jdbcUrl() {
        String url = DatabaseType.MSSQL.jdbcUrl("srv", 1433, "mydb");
        assertTrue(url.startsWith("jdbc:sqlserver://srv:1433;databaseName=mydb"));
    }

    @Test
    void providerReturnsMssqlProvider() {
        assertInstanceOf(MssqlProvider.class, DatabaseType.MSSQL.provider());
    }

    @Test
    void providerReturnsMysqlProvider() {
        assertInstanceOf(MysqlProvider.class, DatabaseType.MYSQL.provider());
        assertInstanceOf(MysqlProvider.class, DatabaseType.MARIADB.provider());
    }

    @Test
    void providerReturnsPostgresProvider() {
        assertInstanceOf(PostgresProvider.class, DatabaseType.POSTGRES.provider());
    }
}
