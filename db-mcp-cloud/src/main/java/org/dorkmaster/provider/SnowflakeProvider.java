package org.dorkmaster.provider;

import org.dorkmaster.provider.JdbcProvider;
import java.util.Set;

public class SnowflakeProvider extends JdbcProvider {

    @Override
    public String type() { return "snowflake"; }

    @Override
    public Set<String> aliases() { return Set.of(); }

    @Override
    public int defaultPort() { return 443; }

    @Override
    public String defaultUser() { return ""; }

    @Override
    public String defaultDatabase() { return ""; }

    @Override
    public String defaultSchema() { return "PUBLIC"; }

    @Override
    public String driverClass() { return "net.snowflake.client.jdbc.SnowflakeDriver"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        String url = String.format("jdbc:snowflake://%s:%d/?db=%s", host, port, database);
        if (schema != null && !schema.isBlank()) {
            url += "&schema=" + schema;
        }
        return url;
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query(
            "SELECT TABLE_NAME AS name, '' AS comment\n" +
            "FROM information_schema.TABLES\n" +
            "WHERE TABLE_SCHEMA = ? AND TABLE_TYPE = 'BASE TABLE'\n" +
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
    public String versionQuery() { return "SELECT CURRENT_VERSION() AS v"; }
}
