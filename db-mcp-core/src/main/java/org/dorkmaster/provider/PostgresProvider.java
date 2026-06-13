package org.dorkmaster.provider;

import java.util.Set;

public class PostgresProvider extends JdbcProvider {

    @Override
    public String type() { return "postgres"; }

    @Override
    public Set<String> aliases() { return Set.of("postgresql", "pgsql"); }

    @Override
    public int defaultPort() { return 5432; }

    @Override
    public String defaultUser() { return "postgres"; }

    @Override
    public String defaultDatabase() { return "postgres"; }

    @Override
    public String defaultSchema() { return "public"; }

    @Override
    public String driverClass() { return "org.postgresql.Driver"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:postgresql://%s:%d/%s", host, port, database);
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query("""
                SELECT tablename AS name,
                       obj_description(
                           (quote_ident(schemaname) || '.' || quote_ident(tablename))::regclass,
                           'pg_class'
                       ) AS comment
                FROM pg_catalog.pg_tables
                WHERE schemaname = ?
                ORDER BY tablename
                """, schema);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query("""
                SELECT
                    COLUMN_NAME       AS name,
                    DATA_TYPE         AS type,
                    IS_NULLABLE       AS nullable,
                    COLUMN_DEFAULT    AS default_value,
                    ''                AS "key",
                    ''                AS extra,
                    ''                AS comment
                FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?
                ORDER BY ORDINAL_POSITION
                """, schema, tableName);
    }

    @Override
    public String versionQuery() { return "SELECT VERSION() AS v"; }
}
