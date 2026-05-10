package org.dorkmaster;

import org.dorkmaster.provider.DatabaseProvider;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class DbService {
    private final DatabaseProvider provider;

    public DbService(DatabaseConfig config) {
        this.provider = config.type().provider();
        this.provider.initialize(config);
    }

    DbService(DatabaseProvider provider) {
        this.provider = provider;
    }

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
}
