package org.dorkmaster.provider;

import java.util.Set;

public class DuckDbProvider extends JdbcProvider {

    @Override
    public String type() {
        return "duckdb";
    }

    @Override
    public Set<String> aliases() {
        return Set.of();
    }

    @Override
    public int defaultPort() {
        return 0;
    }

    @Override
    public String defaultUser() {
        return "";
    }

    @Override
    public String defaultDatabase() {
        return ":memory:";
    }

    @Override
    public String defaultSchema() {
        return "main";
    }

    @Override
    public String driverClass() {
        return "org.duckdb.DuckDBDriver";
    }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return "jdbc:duckdb:" + database;
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query(
            "SELECT table_name AS name, '' AS comment FROM information_schema.tables WHERE table_schema = ? ORDER BY table_name",
            schema);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query(
            "SELECT column_name AS name, data_type AS type, CASE WHEN is_nullable = 'YES' THEN 'YES' ELSE 'NO' END AS nullable, COALESCE(column_default, '') AS default_value, '' AS \"key\", '' AS extra, '' AS comment FROM information_schema.columns WHERE table_schema = ? AND table_name = ? ORDER BY ordinal_position",
            schema, tableName);
    }

    @Override
    public String versionQuery() {
        return "SELECT version() AS v";
    }
}
