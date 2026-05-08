package org.dorkmaster.provider;

public class MssqlProvider extends DatabaseProvider {

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query("""
                SELECT TABLE_NAME AS name, CONVERT(NVARCHAR(200), '') AS comment
                FROM information_schema.TABLES
                WHERE TABLE_TYPE = 'BASE TABLE' AND TABLE_SCHEMA = ?
                ORDER BY TABLE_NAME
                """, schema);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query("""
                SELECT
                    COLUMN_NAME       AS name,
                    DATA_TYPE +
                        CASE WHEN CHARACTER_MAXIMUM_LENGTH IS NOT NULL
                            THEN '(' + CAST(CHARACTER_MAXIMUM_LENGTH AS VARCHAR) + ')'
                            ELSE ''
                        END           AS type,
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
        return "SELECT @@VERSION AS v";
    }
}
