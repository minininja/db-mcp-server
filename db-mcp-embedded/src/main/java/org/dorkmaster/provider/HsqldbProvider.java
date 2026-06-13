package org.dorkmaster.provider;

import java.util.Set;

public class HsqldbProvider extends JdbcProvider {

    @Override
    public String type() {
        return "hsqldb";
    }

    @Override
    public Set<String> aliases() {
        return Set.of("hsql");
    }

    @Override
    public int defaultPort() {
        return 9001;
    }

    @Override
    public String defaultUser() {
        return "sa";
    }

    @Override
    public String defaultDatabase() {
        return "test";
    }

    @Override
    public String driverClass() {
        return "org.hsqldb.jdbc.JDBCDriver";
    }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:hsqldb:hsql://%s:%d/%s", host, port, database);
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query(
            "SELECT TABLE_NAME AS name, '' AS comment FROM information_schema.SYSTEM_TABLES WHERE TABLE_SCHEM = ? AND TABLE_TYPE = 'TABLE' ORDER BY TABLE_NAME",
            schema);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query(
            "SELECT COLUMN_NAME AS name, TYPE_NAME AS type, NULLABLE AS nullable, COLUMN_DEF AS default_value, '' AS \"key\", '' AS extra, '' AS comment FROM information_schema.SYSTEM_COLUMNS WHERE TABLE_SCHEM = ? AND TABLE_NAME = ? ORDER BY ORDINAL_POSITION",
            schema, tableName);
    }

    @Override
    public String versionQuery() {
        return "SELECT SQL_VERSION_MAJOR() AS v";
    }
}
