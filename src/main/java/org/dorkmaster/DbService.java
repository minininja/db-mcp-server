package org.dorkmaster;

import org.dorkmaster.provider.DatabaseProvider;

import java.sql.*;
import java.util.*;

public class DbService {
    private final DatabaseConfig config;
    private final DatabaseProvider provider;

    public DbService(DatabaseConfig config) {
        this.config = config;
        this.provider = config.type().provider();
    }

    DbService(DatabaseConfig config, DatabaseProvider provider) {
        this.config = config;
        this.provider = provider;
    }

    Connection getConnection() throws SQLException {
        try {
            Class.forName(config.driverClass());
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver not found: " + config.driverClass(), e);
        }
        return DriverManager.getConnection(config.jdbcUrl(), config.user(), config.password());
    }

    public List<Map<String, Object>> listTables() throws SQLException {
        DatabaseProvider.QueryInfo qi = provider.listTablesQuery(config.database());
        List<Map<String, Object>> tables = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(qi.sql())) {
            for (int i = 0; i < qi.params().size(); i++) {
                stmt.setObject(i + 1, qi.params().get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("name", rs.getString("name"));
                    row.put("comment", rs.getString("comment"));
                    tables.add(row);
                }
            }
        }
        return tables;
    }

    public List<Map<String, Object>> describeTable(String tableName) throws SQLException {
        DatabaseProvider.QueryInfo qi = provider.describeTableQuery(config.database(), tableName);
        List<Map<String, Object>> columns = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(qi.sql())) {
            for (int i = 0; i < qi.params().size(); i++) {
                stmt.setObject(i + 1, qi.params().get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> col = new LinkedHashMap<>();
                    col.put("name", rs.getString("name"));
                    col.put("type", rs.getString("type"));
                    col.put("nullable", rs.getString("nullable"));
                    col.put("default", rs.getString("default_value"));
                    col.put("key", rs.getString("key"));
                    col.put("extra", rs.getString("extra"));
                    col.put("comment", rs.getString("comment"));
                    columns.add(col);
                }
            }
        }
        return columns;
    }

    public Map<String, Object> runQuery(String sql, List<Object> params) throws SQLException {
        String trimmed = sql.trim().toUpperCase();
        boolean isReadOnly = trimmed.startsWith("SELECT") ||
                trimmed.startsWith("EXPLAIN") ||
                trimmed.startsWith("DESCRIBE") ||
                trimmed.startsWith("SHOW") ||
                trimmed.startsWith("WITH");
        if (!isReadOnly) {
            throw new SQLException("Only read-only queries are allowed (SELECT, EXPLAIN, DESCRIBE, SHOW, WITH)");
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        int rowCount = 0;
        long duration;

        long start = System.nanoTime();
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; params != null && i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                int columnCount = meta.getColumnCount();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= columnCount; i++) {
                        Object val = rs.getObject(i);
                        if (val instanceof Clob clob) {
                            val = clob.getSubString(1, (int) clob.length());
                        } else if (val instanceof Blob blob) {
                            val = blob.getBytes(1, (int) blob.length());
                        }
                        row.put(meta.getColumnLabel(i), val);
                    }
                    rows.add(row);
                    rowCount++;
                }
            }
        }
        duration = System.nanoTime() - start;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("columns", rows.isEmpty() ? List.of() : new ArrayList<>(rows.getFirst().keySet()));
        result.put("rows", rows);
        result.put("rowCount", rowCount);
        result.put("durationMs", duration / 1_000_000.0);
        return result;
    }

    public Map<String, Object> getDatabaseInfo() throws SQLException {
        String version;
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(provider.versionQuery())) {
            rs.next();
            version = rs.getString("v");
        } catch (SQLException e) {
            version = "unknown";
        }

        Map<String, Object> info = new LinkedHashMap<>();
        info.put("type", config.type().name().toLowerCase());
        info.put("host", config.host());
        info.put("port", config.port());
        info.put("database", config.database());
        info.put("user", config.user());
        info.put("version", version);
        return info;
    }
}
