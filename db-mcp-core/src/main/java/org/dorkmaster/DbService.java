package org.dorkmaster;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class DbService {
    private final DatabaseProvider provider;
    private final DatabaseConfig config;

    public DbService(DatabaseConfig config) {
        DatabaseProvider p = PluginLoader.getProvider(config.type());
        this.config = config.withProviderDefaults(p);
        p.initialize(this.config);
        this.provider = p;
    }

    DbService(DatabaseProvider provider) {
        this.config = null;
        this.provider = provider;
    }

    public DatabaseConfig config() { return config; }

    public List<Map<String, Object>> listDatabases() throws SQLException {
        return provider.listDatabases();
    }

    public List<Map<String, Object>> listTables() throws SQLException {
        return provider.listTables();
    }

    public List<Map<String, Object>> describeTable(String tableName) throws SQLException {
        return provider.describeTable(tableName);
    }

    public Map<String, Object> runQuery(String sql, List<Object> params) throws SQLException {
        return provider.runQuery(sql, params);
    }

    public Map<String, Object> getDatabaseInfo() throws SQLException {
        return provider.getDatabaseInfo();
    }

    public String type() { return provider.type(); }
    public boolean supportsIntrospection() { return provider.supportsIntrospection(); }
    public String host() { return config != null ? config.host() : "localhost"; }
    public int port() { return config != null ? config.port() : provider.defaultPort(); }
    public String database() { return config != null ? config.database() : provider.defaultDatabase(); }
    public String user() { return config != null ? config.user() : ""; }
    public String password() { return config != null ? config.password() : ""; }
    public boolean dangerous() { return config != null && config.dangerous(); }
}
