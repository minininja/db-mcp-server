package org.dorkmaster.provider;

public class MysqlProvider extends DatabaseProvider {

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
    public String versionQuery() {
        return "SELECT VERSION() AS v";
    }
}
