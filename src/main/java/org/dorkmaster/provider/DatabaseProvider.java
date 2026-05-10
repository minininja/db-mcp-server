package org.dorkmaster.provider;

import org.dorkmaster.DatabaseConfig;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public abstract class DatabaseProvider {

    public void initialize(DatabaseConfig config) {}

    public List<Map<String, Object>> listDatabases() throws SQLException {
        return List.of();
    }

    public abstract List<Map<String, Object>> listTables() throws SQLException;
    public abstract List<Map<String, Object>> describeTable(String tableName) throws SQLException;
    public abstract Map<String, Object> runQuery(String sql, List<Object> params) throws SQLException;
    public abstract Map<String, Object> getDatabaseInfo() throws SQLException;
}
