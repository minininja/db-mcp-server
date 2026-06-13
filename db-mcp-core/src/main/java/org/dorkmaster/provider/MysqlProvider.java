package org.dorkmaster.provider;

import java.util.Set;

public class MysqlProvider extends JdbcProvider {

    @Override
    public String type() { return "mysql"; }

    @Override
    public Set<String> aliases() { return Set.of(); }

    @Override
    public int defaultPort() { return 3306; }

    @Override
    public String defaultUser() { return "root"; }

    @Override
    public String defaultDatabase() { return "mysql"; }

    @Override
    public String driverClass() { return "com.mysql.cj.jdbc.Driver"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:mysql://%s:%d/%s", host, port, database);
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query("""
                SELECT TABLE_NAME AS name, TABLE_COMMENT AS comment
                FROM information_schema.TABLES
                WHERE TABLE_SCHEMA = ?
                ORDER BY TABLE_NAME
                """, schema);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query("""
                SELECT
                    COLUMN_NAME      AS name,
                    COLUMN_TYPE      AS type,
                    IS_NULLABLE      AS nullable,
                    COLUMN_DEFAULT   AS default_value,
                    COLUMN_KEY       AS `key`,
                    EXTRA            AS extra,
                    COLUMN_COMMENT   AS comment
                FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?
                ORDER BY ORDINAL_POSITION
                """, schema, tableName);
    }

    @Override
    public String versionQuery() { return "SELECT VERSION() AS v"; }
}
