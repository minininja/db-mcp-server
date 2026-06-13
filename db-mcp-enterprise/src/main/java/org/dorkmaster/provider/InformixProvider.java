package org.dorkmaster.provider;

import java.util.Set;

public class InformixProvider extends JdbcProvider {

    @Override
    public String type() { return "informix"; }

    @Override
    public Set<String> aliases() { return Set.of("ibm informix"); }

    @Override
    public int defaultPort() { return 9088; }

    @Override
    public String defaultUser() { return "informix"; }

    @Override
    public String defaultDatabase() { return "sysmaster"; }

    @Override
    public String driverClass() { return "com.informix.jdbc.IfxDriver"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:informix-sqli://%s:%d/%s:informixserver=ol_%s",
                host, port, database, host.replaceAll("[^a-zA-Z0-9]", ""));
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query("""
                SELECT tabname AS name, '' AS comment
                FROM systables
                WHERE tabid >= 100 AND tabtype = 'T'
                ORDER BY tabname
                """);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query("""
                SELECT
                    c.colname AS name,
                    '' AS type,
                    'YES' AS nullable,
                    '' AS default_value,
                    '' AS "key",
                    '' AS extra,
                    '' AS comment
                FROM syscolumns c, systables t
                WHERE c.tabid = t.tabid AND t.tabname = ?
                ORDER BY c.colno
                """, tableName);
    }

    @Override
    public String versionQuery() { return "SELECT 'Informix' AS v FROM systables WHERE tabid = 1"; }
}
