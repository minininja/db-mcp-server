package org.dorkmaster.provider;

public class OracleProvider extends DatabaseProvider {

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query("""
                SELECT TABLE_NAME AS name, COALESCE(COMMENTS, '') AS comment
                FROM all_tab_comments
                WHERE OWNER = ?
                ORDER BY TABLE_NAME
                """, schema);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query("""
                SELECT
                    COLUMN_NAME      AS name,
                    DATA_TYPE        AS type,
                    CASE WHEN NULLABLE = 'Y' THEN 'YES' ELSE 'NO' END AS nullable,
                    DATA_DEFAULT     AS default_value,
                    ''               AS "key",
                    ''               AS extra,
                    ''               AS comment
                FROM all_tab_columns
                WHERE OWNER = ? AND TABLE_NAME = ?
                ORDER BY COLUMN_ID
                """, schema, tableName);
    }

    @Override
    public String versionQuery() {
        return "SELECT version AS v FROM v$instance";
    }
}
