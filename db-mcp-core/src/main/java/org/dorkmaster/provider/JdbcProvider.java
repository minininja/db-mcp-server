package org.dorkmaster.provider;

import org.dorkmaster.DatabaseConfig;
import org.dorkmaster.DatabaseProvider;

import java.sql.*;
import java.util.*;

public abstract class JdbcProvider implements DatabaseProvider {

    public record QueryInfo(String sql, List<Object> params) {}

    protected DatabaseConfig config;

    public abstract String driverClass();
    public abstract String jdbcUrl(String host, int port, String database, String schema);
    public abstract QueryInfo listTablesQuery(String schema);
    public abstract QueryInfo describeTableQuery(String schema, String tableName);
    public abstract String versionQuery();

    @Override
    public void initialize(DatabaseConfig config) {
        this.config = config;
    }

    protected Connection getConnection() throws SQLException {
        try {
            Class.forName(driverClass());
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver not found: " + driverClass(), e);
        }
        return DriverManager.getConnection(
            jdbcUrl(config.host(), config.port(), config.database(), config.schema()),
            config.user(), config.password());
    }

    protected static QueryInfo query(String sql, Object... params) {
        return new QueryInfo(sql, List.of(params));
    }

    protected static String str(ResultSet rs, String label) throws SQLException {
        String v = rs.getString(label);
        return v != null ? v : "";
    }

    @Override
    public List<Map<String, Object>> listDatabases() throws SQLException {
        List<Map<String, Object>> databases = new ArrayList<>();
        try (Connection conn = getConnection()) {
            try (ResultSet rs = conn.getMetaData().getCatalogs()) {
                while (rs.next()) {
                    Map<String, Object> db = new LinkedHashMap<>();
                    db.put("name", rs.getString("TABLE_CAT"));
                    databases.add(db);
                }
            }
        }
        return databases;
    }

    @Override
    public List<Map<String, Object>> listTables() throws SQLException {
        QueryInfo qi = listTablesQuery(config.schema());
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

    @Override
    public List<Map<String, Object>> describeTable(String tableName) throws SQLException {
        QueryInfo qi = describeTableQuery(config.schema(), tableName);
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

    @Override
    public Map<String, Object> runQuery(String sql, List<Object> params) throws SQLException {
        String trimmed = sql.trim().toUpperCase();
        boolean isReadOnly = trimmed.startsWith("SELECT") ||
                trimmed.startsWith("EXPLAIN") ||
                trimmed.startsWith("DESCRIBE") ||
                trimmed.startsWith("SHOW") ||
                trimmed.startsWith("WITH");
        if (!isReadOnly && (config == null || !config.dangerous())) {
            throw new SQLException("Only read-only queries are allowed (SELECT, EXPLAIN, DESCRIBE, SHOW, WITH). Set DB_DANGEROUS=true to enable writes.");
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        int rowCount = 0;
        long start = System.nanoTime();
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; params != null && i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }

            if (!isReadOnly && config != null && config.dangerous()) {
                int updateCount = stmt.executeUpdate();
                long duration = System.nanoTime() - start;
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("columns", List.of());
                result.put("rows", List.of());
                result.put("rowCount", updateCount);
                result.put("durationMs", duration / 1_000_000.0);
                return result;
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
        long duration = System.nanoTime() - start;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("columns", rows.isEmpty() ? List.of() : new ArrayList<>(rows.getFirst().keySet()));
        result.put("rows", rows);
        result.put("rowCount", rowCount);
        result.put("durationMs", duration / 1_000_000.0);
        return result;
    }

    @Override
    public Map<String, Object> getDatabaseInfo() throws SQLException {
        String version;
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(versionQuery())) {
            rs.next();
            version = rs.getString("v");
        } catch (SQLException e) {
            version = "unknown";
        }

        Map<String, Object> info = new LinkedHashMap<>();
        info.put("type", type());
        info.put("host", config.host());
        info.put("port", config.port());
        info.put("database", config.database());
        info.put("user", config.user());
        info.put("version", version);
        return info;
    }
}
