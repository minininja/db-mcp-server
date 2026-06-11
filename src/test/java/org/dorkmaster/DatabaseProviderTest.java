package org.dorkmaster;

import org.dorkmaster.provider.CassandraProvider;
import org.dorkmaster.provider.DuckDbProvider;
import org.dorkmaster.provider.H2Provider;
import org.dorkmaster.provider.MssqlProvider;
import org.dorkmaster.provider.MysqlProvider;
import org.dorkmaster.provider.OracleProvider;
import org.dorkmaster.provider.PostgresProvider;
import org.dorkmaster.provider.SqliteProvider;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DatabaseProviderTest {

    @Test
    void mysqlProviderGeneratesListTablesQuery() {
        var provider = new MysqlProvider();
        var qi = provider.listTablesQuery("mydb");
        assertTrue(qi.sql().contains("TABLE_COMMENT"));
        assertTrue(qi.sql().contains("TABLE_SCHEMA = ?"));
        assertEquals("mydb", qi.params().get(0));
    }

    @Test
    void mysqlProviderGeneratesDescribeTableQuery() {
        var provider = new MysqlProvider();
        var qi = provider.describeTableQuery("mydb", "users");
        assertTrue(qi.sql().contains("COLUMN_KEY"));
        assertEquals(2, qi.params().size());
        assertEquals("mydb", qi.params().get(0));
        assertEquals("users", qi.params().get(1));
    }

    @Test
    void mysqlProviderVersionQuery() {
        var provider = new MysqlProvider();
        assertTrue(provider.versionQuery().contains("VERSION()"));
    }

    @Test
    void postgresProviderGeneratesListTablesQuery() {
        var provider = new PostgresProvider();
        var qi = provider.listTablesQuery("public");
        assertTrue(qi.sql().contains("pg_catalog.pg_tables"));
        assertEquals(1, qi.params().size());
        assertEquals("public", qi.params().get(0));
    }

    @Test
    void postgresProviderGeneratesDescribeTableQuery() {
        var provider = new PostgresProvider();
        var qi = provider.describeTableQuery("public", "users");
        assertTrue(qi.sql().contains("information_schema.COLUMNS"));
        assertEquals(2, qi.params().size());
    }

    @Test
    void postgresProviderVersionQuery() {
        var provider = new PostgresProvider();
        assertTrue(provider.versionQuery().contains("VERSION()"));
    }

    @Test
    void mssqlProviderGeneratesListTablesQuery() {
        var provider = new MssqlProvider();
        var qi = provider.listTablesQuery("dbo");
        assertTrue(qi.sql().contains("TABLE_TYPE = 'BASE TABLE'"));
        assertEquals("dbo", qi.params().get(0));
    }

    @Test
    void mssqlProviderGeneratesDescribeTableQuery() {
        var provider = new MssqlProvider();
        var qi = provider.describeTableQuery("dbo", "users");
        assertTrue(qi.sql().contains("CHARACTER_MAXIMUM_LENGTH"));
        assertEquals(2, qi.params().size());
    }

    @Test
    void mssqlProviderVersionQuery() {
        var provider = new MssqlProvider();
        assertTrue(provider.versionQuery().contains("@@VERSION"));
    }

    @Test
    void h2ProviderGeneratesListTablesQuery() {
        var provider = new H2Provider();
        var qi = provider.listTablesQuery("PUBLIC");
        assertTrue(qi.sql().contains("information_schema.tables"));
        assertTrue(qi.sql().contains("TABLE_SCHEMA = ?"));
        assertEquals("PUBLIC", qi.params().get(0));
    }

    @Test
    void h2ProviderGeneratesDescribeTableQuery() {
        var provider = new H2Provider();
        var qi = provider.describeTableQuery("PUBLIC", "users");
        assertTrue(qi.sql().contains("DATA_TYPE"));
        assertEquals(2, qi.params().size());
        assertEquals("PUBLIC", qi.params().get(0));
        assertEquals("users", qi.params().get(1));
    }

    @Test
    void h2ProviderVersionQuery() {
        var provider = new H2Provider();
        assertTrue(provider.versionQuery().contains("H2VERSION()"));
    }

    @Test
    void oracleProviderGeneratesListTablesQuery() {
        var provider = new OracleProvider();
        var qi = provider.listTablesQuery("SYSTEM");
        assertTrue(qi.sql().contains("all_tab_comments"));
        assertTrue(qi.sql().contains("OWNER = ?"));
        assertEquals("SYSTEM", qi.params().get(0));
    }

    @Test
    void oracleProviderGeneratesDescribeTableQuery() {
        var provider = new OracleProvider();
        var qi = provider.describeTableQuery("SYSTEM", "users");
        assertTrue(qi.sql().contains("all_tab_columns"));
        assertTrue(qi.sql().contains("COLUMN_ID"));
        assertEquals(2, qi.params().size());
        assertEquals("SYSTEM", qi.params().get(0));
        assertEquals("users", qi.params().get(1));
    }

    @Test
    void oracleProviderVersionQuery() {
        var provider = new OracleProvider();
        assertTrue(provider.versionQuery().contains("v$instance"));
    }

    @Test
    void cassandraProviderCanBeInstantiated() {
        var provider = new CassandraProvider();
        assertNotNull(provider);
    }

    @Test
    void sqliteProviderGeneratesListTablesQuery() {
        var provider = new SqliteProvider();
        var qi = provider.listTablesQuery("main");
        assertTrue(qi.sql().contains("sqlite_master"));
        assertTrue(qi.sql().contains("type = 'table'"));
        assertTrue(qi.params().isEmpty());
    }

    @Test
    void sqliteProviderGeneratesDescribeTableQuery() {
        var provider = new SqliteProvider();
        var qi = provider.describeTableQuery("main", "users");
        assertTrue(qi.sql().contains("pragma_table_info"));
        assertEquals(1, qi.params().size());
        assertEquals("users", qi.params().get(0));
    }

    @Test
    void sqliteProviderVersionQuery() {
        var provider = new SqliteProvider();
        assertTrue(provider.versionQuery().contains("sqlite_version()"));
    }

    @Test
    void duckdbProviderGeneratesListTablesQuery() {
        var provider = new DuckDbProvider();
        var qi = provider.listTablesQuery("main");
        assertTrue(qi.sql().contains("information_schema.tables"));
        assertTrue(qi.sql().contains("table_schema = ?"));
        assertEquals("main", qi.params().get(0));
    }

    @Test
    void duckdbProviderGeneratesDescribeTableQuery() {
        var provider = new DuckDbProvider();
        var qi = provider.describeTableQuery("main", "users");
        assertTrue(qi.sql().contains("information_schema.columns"));
        assertTrue(qi.sql().contains("table_schema = ?"));
        assertEquals(2, qi.params().size());
        assertEquals("main", qi.params().get(0));
        assertEquals("users", qi.params().get(1));
    }

    @Test
    void duckdbProviderVersionQuery() {
        var provider = new DuckDbProvider();
        assertTrue(provider.versionQuery().contains("version()"));
    }
}
