package org.dorkmaster.provider;

import java.util.Set;

public class DerbyProvider extends JdbcProvider {

    @Override
    public String type() {
        return "derby";
    }

    @Override
    public Set<String> aliases() {
        return Set.of("apache derby");
    }

    @Override
    public int defaultPort() {
        return 1527;
    }

    @Override
    public String defaultUser() {
        return "APP";
    }

    @Override
    public String defaultDatabase() {
        return "mydb";
    }

    @Override
    public String driverClass() {
        return "org.apache.derby.jdbc.ClientDriver";
    }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:derby://%s:%d/%s", host, port, database);
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query(
            "SELECT TABLENAME AS name, '' AS comment FROM SYS.SYSTABLES t, SYS.SYSSCHEMAS s WHERE t.SCHEMAID = s.SCHEMAID AND s.SCHEMANAME = ? ORDER BY TABLENAME",
            schema);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query(
            "SELECT c.COLUMNNAME AS name, UPPER(c.COLUMNDATATYPE) AS type, CASE WHEN c.NULLABLE = 'Y' THEN 'YES' ELSE 'NO' END AS nullable, c.COLUMNDEFAULT AS default_value, '' AS \"key\", '' AS extra, '' AS comment FROM SYS.SYSCOLUMNS c, SYS.SYSTABLES t, SYS.SYSSCHEMAS s WHERE c.REFERENCEID = t.TABLEID AND t.SCHEMAID = s.SCHEMAID AND s.SCHEMANAME = ? AND t.TABLENAME = ? ORDER BY c.COLUMNNUMBER",
            schema, tableName);
    }

    @Override
    public String versionQuery() {
        return "VALUES SYSCS_UTIL.SYSCS_GET_DATABASE_VERSION()";
    }
}
