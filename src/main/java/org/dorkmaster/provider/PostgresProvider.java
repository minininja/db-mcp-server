package org.dorkmaster.provider;

public class PostgresProvider extends DatabaseProvider {

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query("""
                SELECT tablename AS name,
                       obj_description(
                           (quote_ident(schemaname) || '.' || quote_ident(tablename))::regclass,
                           'pg_class'
                       ) AS comment
                FROM pg_catalog.pg_tables
                WHERE schemaname NOT IN ('pg_catalog', 'information_schema')
                ORDER BY tablename
                """);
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
    public String versionQuery() {
        return "SELECT VERSION() AS v";
    }
}
