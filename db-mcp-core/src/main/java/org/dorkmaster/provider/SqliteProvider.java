package org.dorkmaster.provider;

import java.util.Set;

public class SqliteProvider extends JdbcProvider {

    @Override
    public String type() { return "sqlite"; }

    @Override
    public Set<String> aliases() { return Set.of("sqlite3"); }

    @Override
    public int defaultPort() { return 0; }

    @Override
    public String defaultUser() { return ""; }

    @Override
    public String defaultDatabase() { return ":memory:"; }

    @Override
    public String driverClass() { return "org.sqlite.JDBC"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return "jdbc:sqlite:" + database;
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query("""
                SELECT name AS name, '' AS comment
                FROM sqlite_master
                WHERE type = 'table'
                ORDER BY name
                """);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query("""
                SELECT
                    name              AS name,
                    type              AS type,
                    CASE WHEN [notnull] = 0 THEN 'YES' ELSE 'NO' END AS nullable,
                    dflt_value        AS default_value,
                    CASE WHEN pk > 0 THEN 'PRI' ELSE '' END AS "key",
                    ''                AS extra,
                    ''                AS comment
                FROM pragma_table_info(?)
                """, tableName);
    }

    @Override
    public String versionQuery() { return "SELECT sqlite_version() AS v"; }
}
