package org.dorkmaster.provider;

import java.util.Set;

public class Db2Provider extends JdbcProvider {

    @Override
    public String type() { return "db2"; }

    @Override
    public Set<String> aliases() { return Set.of("ibm db2", "ibm db/2"); }

    @Override
    public int defaultPort() { return 50000; }

    @Override
    public String defaultUser() { return "db2inst1"; }

    @Override
    public String defaultDatabase() { return "sample"; }

    @Override
    public String driverClass() { return "com.ibm.db2.jcc.DB2Driver"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:db2://%s:%d/%s", host, port, database);
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query("""
                SELECT TABNAME AS name, CAST(COALESCE(REMARKS, '') AS VARCHAR(200)) AS comment
                FROM SYSCAT.TABLES
                WHERE TABSCHEMA = ? AND TYPE = 'T'
                ORDER BY TABNAME
                """, schema);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query("""
                SELECT
                    COLNAME AS name,
                    TYPENAME AS type,
                    CASE WHEN NULLS = 'Y' THEN 'YES' ELSE 'NO' END AS nullable,
                    COALESCE(DEFAULT, '') AS default_value,
                    CASE WHEN KEYSEQ > 0 THEN 'PRI' ELSE '' END AS "key",
                    COALESCE(GENERATED, '') AS extra,
                    CAST(COALESCE(REMARKS, '') AS VARCHAR(200)) AS comment
                FROM SYSCAT.COLUMNS
                WHERE TABSCHEMA = ? AND TABNAME = ?
                ORDER BY COLNO
                """, schema, tableName);
    }

    @Override
    public String versionQuery() { return "SELECT 'DB2' AS v FROM sysibm.sysdummy1"; }
}
