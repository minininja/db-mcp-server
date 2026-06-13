package org.dorkmaster.provider;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.*;
import org.dorkmaster.DatabaseConfig;
import org.dorkmaster.DatabaseProvider;

import java.net.InetSocketAddress;
import java.sql.SQLException;
import java.util.*;

public class CassandraProvider implements DatabaseProvider {

    private DatabaseConfig config;
    private CqlSession session;

    @Override
    public String type() { return "cassandra"; }

    @Override
    public Set<String> aliases() { return Set.of("cql"); }

    @Override
    public int defaultPort() { return 9042; }

    @Override
    public String defaultUser() { return "cassandra"; }

    @Override
    public String defaultDatabase() { return ""; }

    @Override
    public void initialize(DatabaseConfig config) {
        this.config = config;
    }

    private CqlSession session() {
        if (session == null) {
            session = CqlSession.builder()
                    .addContactPoint(new InetSocketAddress(config.host(), config.port()))
                    .withLocalDatacenter("datacenter1")
                    .withAuthCredentials(config.user(), config.password())
                    .build();
        }
        return session;
    }

    @Override
    public List<Map<String, Object>> listDatabases() throws SQLException {
        try {
            List<Map<String, Object>> keyspaces = new ArrayList<>();
            ResultSet rs = session().execute("SELECT keyspace_name FROM system_schema.keyspaces");
            for (Row row : rs) {
                Map<String, Object> ks = new LinkedHashMap<>();
                ks.put("name", row.getString("keyspace_name"));
                keyspaces.add(ks);
            }
            return keyspaces;
        } catch (Exception e) {
            throw new SQLException("Error listing keyspaces: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Map<String, Object>> listTables() throws SQLException {
        try {
            String ks = config.database();
            if (ks == null || ks.isBlank()) {
                throw new SQLException("DB_NAME (keyspace) is required for Cassandra");
            }
            List<Map<String, Object>> tables = new ArrayList<>();
            ResultSet rs = session().execute(
                    "SELECT table_name, comment FROM system_schema.tables WHERE keyspace_name = ?",
                    ks);
            for (Row row : rs) {
                Map<String, Object> t = new LinkedHashMap<>();
                t.put("name", row.getString("table_name"));
                t.put("comment", row.getString("comment") != null ? row.getString("comment") : "");
                tables.add(t);
            }
            return tables;
        } catch (SQLException e) {
            throw e;
        } catch (Exception e) {
            throw new SQLException("Error listing tables: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Map<String, Object>> describeTable(String tableName) throws SQLException {
        try {
            String ks = config.database();
            if (ks == null || ks.isBlank()) {
                throw new SQLException("DB_NAME (keyspace) is required for Cassandra");
            }
            ResultSet rs = session().execute(
                    "SELECT column_name, type, kind, position FROM system_schema.columns WHERE keyspace_name = ? AND table_name = ? ORDER BY position",
                    ks, tableName);
            List<Map<String, Object>> columns = new ArrayList<>();
            for (Row row : rs) {
                Map<String, Object> col = new LinkedHashMap<>();
                col.put("name", row.getString("column_name"));
                col.put("type", row.getString("type"));
                col.put("nullable", "YES");
                col.put("default", "");
                String kind = row.getString("kind");
                col.put("key", "partition_key".equals(kind) || "clustering".equals(kind) ? "PRI" : "");
                col.put("extra", "clustering".equals(kind) ? "CLUSTERING" : "");
                col.put("comment", "");
                columns.add(col);
            }
            return columns;
        } catch (Exception e) {
            throw new SQLException("Error describing table: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> runQuery(String sql, List<Object> params) throws SQLException {
        String trimmed = sql.trim().toUpperCase();
        boolean isReadOnly = trimmed.startsWith("SELECT") || trimmed.startsWith("DESCRIBE");
        if (!isReadOnly && !config.dangerous()) {
            throw new SQLException("Only read-only queries are allowed on Cassandra (SELECT, DESCRIBE). Set DB_DANGEROUS=true to enable writes.");
        }

        try {
            SimpleStatement statement;
            if (params != null && !params.isEmpty()) {
                statement = SimpleStatement.newInstance(sql, params.toArray());
            } else {
                statement = SimpleStatement.newInstance(sql);
            }

            long start = System.nanoTime();

            if (!isReadOnly && config.dangerous()) {
                session().execute(statement);
                long duration = System.nanoTime() - start;
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("columns", List.of());
                result.put("rows", List.of());
                result.put("rowCount", 0);
                result.put("durationMs", duration / 1_000_000.0);
                return result;
            }

            ResultSet rs = session().execute(statement);
            long duration = System.nanoTime() - start;

            ColumnDefinitions cols = rs.getColumnDefinitions();
            List<String> columns = new ArrayList<>();
            for (int i = 0; i < cols.size(); i++) {
                columns.add(cols.get(i).getName().asInternal());
            }

            List<Map<String, Object>> rows = new ArrayList<>();
            for (Row row : rs) {
                Map<String, Object> rowMap = new LinkedHashMap<>();
                for (int i = 0; i < columns.size(); i++) {
                    Object val = row.getObject(i);
                    rowMap.put(columns.get(i), val);
                }
                rows.add(rowMap);
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("columns", columns);
            result.put("rows", rows);
            result.put("rowCount", rows.size());
            result.put("durationMs", duration / 1_000_000.0);
            return result;
        } catch (Exception e) {
            throw new SQLException("Query error: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> getDatabaseInfo() throws SQLException {
        try {
            ResultSet rs = session().execute("SELECT release_version FROM system.local");
            Row row = rs.one();
            Map<String, Object> info = new LinkedHashMap<>();
            info.put("type", "cassandra");
            info.put("host", config.host() + ":" + config.port());
            info.put("port", config.port());
            info.put("database", config.database());
            info.put("user", config.user());
            info.put("version", row != null ? row.getString("release_version") : "unknown");
            return info;
        } catch (Exception e) {
            throw new SQLException("Error getting database info: " + e.getMessage(), e);
        }
    }
}
