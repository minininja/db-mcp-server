package org.dorkmaster.provider;

public class H2Provider extends JdbcProvider {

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
                    COLUMN_NAME       AS name,
                    DATA_TYPE         AS type,
                    IS_NULLABLE       AS nullable,
                    COLUMN_DEFAULT    AS default_value,
                    ''                AS "key",
                    ''                AS extra,
                    CAST(COALESCE(REMARKS, '') AS VARCHAR) AS comment
                FROM information_schema.columns
                WHERE TABLE_SCHEMA = ? AND UPPER(TABLE_NAME) = UPPER(?)
                ORDER BY ORDINAL_POSITION
                """, schema, tableName);
    }

    @Override
    public String versionQuery() {
        return "SELECT H2VERSION() AS v";
    }
}
