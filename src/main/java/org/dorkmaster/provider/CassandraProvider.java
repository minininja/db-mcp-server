package org.dorkmaster.provider;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.ColumnDefinitions;
import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.datastax.oss.driver.api.core.cql.SimpleStatement;
import org.dorkmaster.DatabaseConfig;

import java.net.InetSocketAddress;
import java.sql.SQLException;
import java.util.*;

public class CassandraProvider extends DatabaseProvider {

    private DatabaseConfig config;
    private CqlSession session;

    @Override
    public void initialize(DatabaseConfig config) {
        this.config = config;
    }

    private CqlSession session() {
        if (session == null || session.isClosed()) {
            var builder = CqlSession.builder()
                    .addContactPoint(new InetSocketAddress(config.host(), config.port()))
                    .withLocalDatacenter("datacenter1");
            if (config.user() != null && !config.user().isBlank()) {
                builder = builder.withAuthCredentials(config.user(), config.password());
            }
            if (config.database() != null && !config.database().isBlank()) {
                builder = builder.withKeyspace(config.database());
            }
            session = builder.build();
        }
        return session;
    }

    @Override
    public List<Map<String, Object>> listDatabases() throws SQLException {
        try {
            ResultSet rs = session().execute(SimpleStatement.newInstance(
                    "SELECT keyspace_name FROM system_schema.keyspaces"));
            List<Map<String, Object>> keyspaces = new ArrayList<>();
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
            String cql;
            List<Object> params = new ArrayList<>();
            if (config.database() != null && !config.database().isBlank()) {
                cql = "SELECT table_name, comment FROM system_schema.tables WHERE keyspace_name = ?";
                params.add(config.database());
            } else {
                cql = "SELECT keyspace_name, table_name, comment FROM system_schema.tables WHERE keyspace_name NOT IN ('system', 'system_schema', 'system_distributed', 'system_auth', 'system_traces') ALLOW FILTERING";
            }

            ResultSet rs = session().execute(SimpleStatement.newInstance(cql, params.toArray()));
            List<Map<String, Object>> tables = new ArrayList<>();
            for (Row row : rs) {
                Map<String, Object> t = new LinkedHashMap<>();
                if (config.database() != null && !config.database().isBlank()) {
                    t.put("name", row.getString("table_name"));
                } else {
                    t.put("name", row.getString("keyspace_name") + "." + row.getString("table_name"));
                }
                String comment = row.getString("comment");
                t.put("comment", comment != null ? comment : "");
                tables.add(t);
            }
            return tables;
        } catch (Exception e) {
            throw new SQLException("Error listing tables: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Map<String, Object>> describeTable(String tableName) throws SQLException {
        try {
            String keyspace = config.database();
            String table = tableName;

            if (tableName.contains(".")) {
                String[] parts = tableName.split("\\.", 2);
                keyspace = parts[0];
                table = parts[1];
            }

            if (keyspace == null || keyspace.isBlank()) {
                throw new SQLException("Keyspace is required. Set DB_NAME or use 'keyspace.table' format.");
            }

            ResultSet rs = session().execute(SimpleStatement.newInstance(
                    "SELECT column_name, type, kind, position FROM system_schema.columns WHERE keyspace_name = ? AND table_name = ?",
                    keyspace, table
            ));

            List<Map<String, Object>> columns = new ArrayList<>();
            for (Row row : rs) {
                Map<String, Object> col = new LinkedHashMap<>();
                col.put("name", row.getString("column_name"));
                col.put("type", row.getString("type"));
                String kind = row.getString("kind");
                col.put("nullable", "partition_key".equals(kind) || "clustering".equals(kind) ? "NO" : "YES");
                col.put("default", "");
                col.put("key", kind);
                col.put("extra", String.valueOf(row.getInt("position")));
                col.put("comment", "");
                columns.add(col);
            }
            return columns;
        } catch (SQLException e) {
            throw e;
        } catch (Exception e) {
            throw new SQLException("Error describing table: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> runQuery(String sql, List<Object> params) throws SQLException {
        if (!sql.trim().toUpperCase().startsWith("SELECT")) {
            throw new SQLException("Only SELECT queries are allowed on Cassandra");
        }

        try {
            SimpleStatement stmt = params != null && !params.isEmpty()
                    ? SimpleStatement.newInstance(sql, params.toArray())
                    : SimpleStatement.newInstance(sql);

            long start = System.nanoTime();
            ResultSet rs = session().execute(stmt);
            long duration = System.nanoTime() - start;

            ColumnDefinitions colDefs = rs.getColumnDefinitions();
            List<String> columns = new ArrayList<>();
            for (int i = 0; i < colDefs.size(); i++) {
                columns.add(colDefs.get(i).getName().asInternal());
            }

            List<Map<String, Object>> rows = new ArrayList<>();
            for (Row row : rs) {
                Map<String, Object> rowMap = new LinkedHashMap<>();
                for (String col : columns) {
                    rowMap.put(col, row.getObject(col));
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
            ResultSet rs = session().execute(SimpleStatement.newInstance("SELECT release_version FROM system.local"));
            Row row = rs.one();
            String version = row != null ? row.getString("release_version") : "unknown";

            Map<String, Object> info = new LinkedHashMap<>();
            info.put("type", "cassandra");
            info.put("host", config.host());
            info.put("port", config.port());
            info.put("database", config.database() != null ? config.database() : "");
            info.put("user", config.user());
            info.put("version", version);
            return info;
        } catch (Exception e) {
            throw new SQLException("Error getting database info: " + e.getMessage(), e);
        }
    }
}
