package org.dorkmaster.provider;

import java.util.Set;

public class SybaseProvider extends JdbcProvider {

    @Override
    public String type() { return "sybase"; }

    @Override
    public Set<String> aliases() { return Set.of("sybase ase", "ase"); }

    @Override
    public int defaultPort() { return 5000; }

    @Override
    public String defaultUser() { return "sa"; }

    @Override
    public String defaultDatabase() { return "master"; }

    @Override
    public String driverClass() { return "net.sourceforge.jtds.jdbc.Driver"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:jtds:sybase://%s:%d/%s", host, port, database);
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query("""
                SELECT TABLE_NAME AS name, '' AS comment
                FROM information_schema.TABLES
                WHERE TABLE_TYPE = 'BASE TABLE'
                ORDER BY TABLE_NAME
                """);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query("""
                SELECT
                    COLUMN_NAME AS name,
                    DATA_TYPE AS type,
                    IS_NULLABLE AS nullable,
                    COLUMN_DEFAULT AS default_value,
                    '' AS "key",
                    '' AS extra,
                    '' AS comment
                FROM information_schema.COLUMNS
                WHERE TABLE_NAME = ?
                ORDER BY ORDINAL_POSITION
                """, tableName);
    }

    @Override
    public String versionQuery() { return "SELECT @@VERSION AS v"; }
}
