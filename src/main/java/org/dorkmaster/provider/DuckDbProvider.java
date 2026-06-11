package org.dorkmaster.provider;

public class DuckDbProvider extends JdbcProvider {

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query("""
                SELECT table_name AS name, '' AS comment
                FROM information_schema.tables
                WHERE table_schema = ? AND table_type = 'BASE TABLE'
                ORDER BY table_name
                """, schema);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query("""
                SELECT
                    column_name       AS name,
                    data_type         AS type,
                    is_nullable       AS nullable,
                    column_default    AS default_value,
                    ''                AS "key",
                    ''                AS extra,
                    ''                AS comment
                FROM information_schema.columns
                WHERE table_schema = ? AND table_name = ?
                ORDER BY ordinal_position
                """, schema, tableName);
    }

    @Override
    public String versionQuery() {
        return "SELECT version() AS v";
    }
}
