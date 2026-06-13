package org.dorkmaster.provider;

import org.dorkmaster.DatabaseConfig;

import java.sql.SQLException;
import java.util.*;

public class ByoProvider extends JdbcProvider {

    @Override
    public String type() { return "byo"; }

    @Override
    public Set<String> aliases() { return Set.of("bring your own", "generic"); }

    @Override
    public int defaultPort() { return 0; }

    @Override
    public String defaultUser() { return ""; }

    @Override
    public String defaultDatabase() { return ""; }

    @Override
    public String driverClass() {
        String cls = System.getenv("DB_DRIVER_CLASS");
        if (cls == null || cls.isBlank()) {
            throw new IllegalStateException("DB_DRIVER_CLASS is required for 'byo' type");
        }
        return cls;
    }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        String url = System.getenv("DB_JDBC_URL");
        if (url == null || url.isBlank()) {
            throw new IllegalStateException("DB_JDBC_URL is required for 'byo' type");
        }
        return url;
    }

    @Override
    public boolean supportsIntrospection() { return false; }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        throw new UnsupportedOperationException("BYO provider does not support listing tables");
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        throw new UnsupportedOperationException("BYO provider does not support describing tables");
    }

    @Override
    public String versionQuery() { return "SELECT 1 AS v"; }

    @Override
    public List<Map<String, Object>> listDatabases() { return List.of(); }

    @Override
    public List<Map<String, Object>> listTables() throws SQLException {
        throw new SQLException("BYO provider does not support listing tables");
    }

    @Override
    public List<Map<String, Object>> describeTable(String tableName) throws SQLException {
        throw new SQLException("BYO provider does not support describing tables");
    }

    @Override
    public Map<String, Object> getDatabaseInfo() throws SQLException {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("type", "byo");
        info.put("host", config != null ? config.host() : "");
        info.put("port", config != null ? config.port() : 0);
        info.put("database", config != null ? config.database() : "");
        info.put("user", config != null ? config.user() : "");
        info.put("version", "byo");
        return info;
    }
}
