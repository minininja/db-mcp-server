package org.dorkmaster.provider;

public class SqliteProvider extends JdbcProvider {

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
    public String versionQuery() {
        return "SELECT sqlite_version() AS v";
    }
}
