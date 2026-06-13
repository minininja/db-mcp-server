package org.dorkmaster.provider;

import org.dorkmaster.provider.JdbcProvider;
import java.util.Set;

public class ClickHouseProvider extends JdbcProvider {

    @Override
    public String type() { return "clickhouse"; }

    @Override
    public Set<String> aliases() { return Set.of("click house"); }

    @Override
    public int defaultPort() { return 8123; }

    @Override
    public String defaultUser() { return "default"; }

    @Override
    public String defaultDatabase() { return "default"; }

    @Override
    public String driverClass() { return "com.clickhouse.jdbc.ClickHouseDriver"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:clickhouse://%s:%d/%s", host, port, database);
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query(
            "SELECT name AS name, '' AS comment\n" +
            "FROM system.tables\n" +
            "WHERE database = ?\n" +
            "ORDER BY name",
            schema
        );
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query(
            "SELECT\n" +
            "    name AS name,\n" +
            "    type AS type,\n" +
            "    '' AS nullable,\n" +
            "    '' AS default_value,\n" +
            "    '' AS \"key\",\n" +
            "    '' AS extra,\n" +
            "    '' AS comment\n" +
            "FROM system.columns\n" +
            "WHERE database = ? AND table = ?\n" +
            "ORDER BY position",
            schema, tableName
        );
    }

    @Override
    public String versionQuery() { return "SELECT VERSION() AS v"; }
}
