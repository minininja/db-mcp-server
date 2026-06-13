package org.dorkmaster.provider;

import java.util.Set;

public class H2Provider extends JdbcProvider {

    @Override
    public String type() { return "h2"; }

    @Override
    public Set<String> aliases() { return Set.of(); }

    @Override
    public int defaultPort() { return 9092; }

    @Override
    public String defaultUser() { return "sa"; }

    @Override
    public String defaultDatabase() { return "test"; }

    @Override
    public String defaultSchema() { return "PUBLIC"; }

    @Override
    public String driverClass() { return "org.h2.Driver"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:h2:tcp://%s:%d/%s", host, port, database);
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query("""
                SELECT TABLE_NAME AS name, CAST(COALESCE(REMARKS, '') AS VARCHAR) AS comment
                FROM information_schema.tables
                WHERE TABLE_SCHEMA = ?
                ORDER BY TABLE_NAME
                """, schema);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query("""
                SELECT
                    COLUMN_NAME          AS name,
                    TYPE_NAME            AS type,
                    CASE WHEN NULLABLE = 1 THEN 'YES' ELSE 'NO' END AS nullable,
                    COLUMN_DEFAULT       AS default_value,
                    CASE WHEN PRIMARY_KEY = TRUE THEN 'PRI' ELSE '' END AS "key",
                    CASE WHEN AUTO_INCREMENT = TRUE THEN 'auto_increment' ELSE '' END AS extra,
                    CAST(COALESCE(REMARKS, '') AS VARCHAR) AS comment
                FROM information_schema.columns
                WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?
                ORDER BY ORDINAL_POSITION
                """, schema, tableName);
    }

    @Override
    public String versionQuery() { return "SELECT H2VERSION() AS v"; }
}
