package org.dorkmaster.provider;

import org.dorkmaster.provider.JdbcProvider;
import java.util.Set;

public class HanaProvider extends JdbcProvider {

    @Override
    public String type() { return "hana"; }

    @Override
    public Set<String> aliases() { return Set.of("sap hana", "sap hana db"); }

    @Override
    public int defaultPort() { return 30015; }

    @Override
    public String defaultUser() { return "SYSTEM"; }

    @Override
    public String defaultDatabase() { return "HXE"; }

    @Override
    public String driverClass() { return "com.sap.db.jdbc.Driver"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:sap://%s:%d/?databaseName=%s", host, port, database);
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query(
            "SELECT TABLE_NAME AS name, COMMENTS AS comment\n" +
            "FROM PUBLIC.TABLES\n" +
            "WHERE SCHEMA_NAME = ? AND TABLE_TYPE = 'TABLE'\n" +
            "ORDER BY TABLE_NAME",
            schema
        );
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query(
            "SELECT\n" +
            "    COLUMN_NAME AS name,\n" +
            "    DATA_TYPE_NAME AS type,\n" +
            "    IS_NULLABLE AS nullable,\n" +
            "    DEFAULT_VALUE AS default_value,\n" +
            "    '' AS \"key\",\n" +
            "    '' AS extra,\n" +
            "    COMMENTS AS comment\n" +
            "FROM PUBLIC.TABLE_COLUMNS\n" +
            "WHERE SCHEMA_NAME = ? AND TABLE_NAME = ?\n" +
            "ORDER BY POSITION",
            schema, tableName
        );
    }

    @Override
    public String versionQuery() { return "SELECT VERSION AS v FROM M_DATABASE"; }
}
