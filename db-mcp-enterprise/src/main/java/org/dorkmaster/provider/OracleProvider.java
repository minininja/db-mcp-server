package org.dorkmaster.provider;

import java.util.Set;

public class OracleProvider extends JdbcProvider {

    @Override
    public String type() { return "oracle"; }

    @Override
    public Set<String> aliases() { return Set.of(); }

    @Override
    public int defaultPort() { return 1521; }

    @Override
    public String defaultUser() { return "system"; }

    @Override
    public String defaultDatabase() { return "XE"; }

    @Override
    public String driverClass() { return "oracle.jdbc.OracleDriver"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:oracle:thin:@%s:%d:%s", host, port, database);
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query("""
                SELECT TABLE_NAME AS name, COALESCE(COMMENTS, '') AS comment
                FROM ALL_TABLES t LEFT JOIN ALL_TAB_COMMENTS c USING (TABLE_NAME)
                WHERE t.OWNER = ?
                ORDER BY TABLE_NAME
                """, schema);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query("""
                SELECT
                    c.COLUMN_NAME AS name,
                    c.DATA_TYPE AS type,
                    CASE WHEN c.NULLABLE = 'Y' THEN 'YES' ELSE 'NO' END AS nullable,
                    c.DATA_DEFAULT AS default_value,
                    CASE WHEN pk.COLUMN_NAME IS NOT NULL THEN 'PRI' ELSE '' END AS "key",
                    '' AS extra,
                    COALESCE(cm.COMMENTS, '') AS comment
                FROM ALL_TAB_COLUMNS c
                LEFT JOIN ALL_COL_COMMENTS cm
                    ON c.TABLE_NAME = cm.TABLE_NAME AND c.COLUMN_NAME = cm.COLUMN_NAME AND c.OWNER = cm.OWNER
                LEFT JOIN (SELECT cols.TABLE_NAME, cols.COLUMN_NAME, cols.OWNER
                           FROM ALL_CONSTRAINTS cons, ALL_CONS_COLUMNS cols
                           WHERE cons.CONSTRAINT_NAME = cols.CONSTRAINT_NAME
                             AND cons.CONSTRAINT_TYPE = 'P') pk
                    ON c.TABLE_NAME = pk.TABLE_NAME AND c.COLUMN_NAME = pk.COLUMN_NAME AND c.OWNER = pk.OWNER
                WHERE c.OWNER = ? AND c.TABLE_NAME = ?
                ORDER BY c.COLUMN_ID
                """, schema, tableName);
    }

    @Override
    public String versionQuery() { return "SELECT 'Oracle' AS v FROM dual"; }
}
