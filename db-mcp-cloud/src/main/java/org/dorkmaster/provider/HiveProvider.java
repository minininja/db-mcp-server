package org.dorkmaster.provider;

import org.dorkmaster.provider.JdbcProvider;
import java.util.Set;

public class HiveProvider extends JdbcProvider {

    @Override
    public String type() { return "hive"; }

    @Override
    public Set<String> aliases() { return Set.of("apache hive"); }

    @Override
    public int defaultPort() { return 10000; }

    @Override
    public String defaultUser() { return ""; }

    @Override
    public String defaultDatabase() { return "default"; }

    @Override
    public String driverClass() { return "org.apache.hive.jdbc.HiveDriver"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:hive2://%s:%d/%s", host, port, database);
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query(
            "SELECT TABLE_NAME AS name, '' AS comment\n" +
            "FROM information_schema.TABLES\n" +
            "WHERE TABLE_SCHEMA = ?\n" +
            "ORDER BY TABLE_NAME",
            schema
        );
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query(
            "SELECT\n" +
            "    COLUMN_NAME AS name,\n" +
            "    DATA_TYPE AS type,\n" +
            "    IS_NULLABLE AS nullable,\n" +
            "    COLUMN_DEFAULT AS default_value,\n" +
            "    '' AS \"key\",\n" +
            "    '' AS extra,\n" +
            "    '' AS comment\n" +
            "FROM information_schema.COLUMNS\n" +
            "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?\n" +
            "ORDER BY ORDINAL_POSITION",
            schema, tableName
        );
    }

    @Override
    public String versionQuery() { return "SELECT version() AS v"; }
}
