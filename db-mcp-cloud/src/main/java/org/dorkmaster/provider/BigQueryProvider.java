package org.dorkmaster.provider;

import com.google.cloud.bigquery.*;
import org.dorkmaster.DatabaseConfig;
import org.dorkmaster.DatabaseProvider;
import java.sql.SQLException;
import java.util.*;

public class BigQueryProvider implements DatabaseProvider {

    private DatabaseConfig config;
    private BigQuery bigQuery;

    @Override
    public String type() { return "bigquery"; }

    @Override
    public Set<String> aliases() { return Set.of("google bigquery"); }

    @Override
    public int defaultPort() { return 0; }

    @Override
    public String defaultUser() { return ""; }

    @Override
    public String defaultDatabase() { return ""; }

    @Override
    public void initialize(DatabaseConfig config) {
        this.config = config;
    }

    private BigQuery client() {
        if (bigQuery == null) {
            bigQuery = BigQueryOptions.getDefaultInstance().getService();
        }
        return bigQuery;
    }

    private String projectId() {
        return config.database() != null && !config.database().isBlank()
                ? config.database()
                : client().getOptions().getProjectId();
    }

    private String dataset() {
        String s = config.schema();
        if (s != null && !s.isBlank()) return s;
        return null;
    }

    @Override
    public List<Map<String, Object>> listDatabases() throws SQLException {
        try {
            List<Map<String, Object>> datasets = new ArrayList<>();
            for (Dataset ds : client().listDatasets(projectId()).iterateAll()) {
                Map<String, Object> d = new LinkedHashMap<>();
                d.put("name", ds.getDatasetId().getDataset());
                datasets.add(d);
            }
            return datasets;
        } catch (Exception e) {
            throw new SQLException("Error listing datasets: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Map<String, Object>> listTables() throws SQLException {
        try {
            String dsName = dataset();
            if (dsName == null) {
                throw new SQLException("DB_SCHEMA (dataset name) is required for BigQuery");
            }
            List<Map<String, Object>> tables = new ArrayList<>();
            for (Table table : client().listTables(DatasetId.of(projectId(), dsName)).iterateAll()) {
                Map<String, Object> t = new LinkedHashMap<>();
                t.put("name", table.getTableId().getTable());
                t.put("comment", "");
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
            String dsName = dataset();
            if (dsName == null) {
                throw new SQLException("DB_SCHEMA (dataset name) is required for BigQuery");
            }

            String ds = dsName;
            String table = tableName;
            if (tableName.contains(".")) {
                String[] parts = tableName.split("\\.", 2);
                ds = parts[0];
                table = parts[1];
            }

            Table t = client().getTable(TableId.of(projectId(), ds, table));
            if (t == null) {
                throw new SQLException("Table not found: " + tableName);
            }

            Schema schema = t.getDefinition().getSchema();
            if (schema == null) return List.of();

            List<Map<String, Object>> columns = new ArrayList<>();
            for (com.google.cloud.bigquery.Field field : schema.getFields()) {
                Map<String, Object> col = new LinkedHashMap<>();
                col.put("name", field.getName());
                col.put("type", field.getType().name());
                col.put("nullable", field.getMode() == Field.Mode.REQUIRED ? "NO" : "YES");
                col.put("default", "");
                col.put("key", "");
                col.put("extra", "");
                col.put("comment", field.getDescription() != null ? field.getDescription() : "");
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
        String trimmed = sql.trim().toUpperCase();
        boolean isReadOnly = trimmed.startsWith("SELECT") || trimmed.startsWith("WITH") ||
                trimmed.startsWith("EXPLAIN") || trimmed.startsWith("DESCRIBE") || trimmed.startsWith("SHOW");
        if (!isReadOnly && !config.dangerous()) {
            throw new SQLException("Only read-only queries are allowed on BigQuery. Set DB_DANGEROUS=true to enable writes.");
        }

        try {
            QueryJobConfiguration queryConfig;
            if (params != null && !params.isEmpty()) {
                QueryParameterValue[] values = new QueryParameterValue[params.size()];
                for (int i = 0; i < params.size(); i++) {
                    values[i] = QueryParameterValue.string(params.get(i).toString());
                }
                queryConfig = QueryJobConfiguration.newBuilder(sql)
                        .setPositionalParameters(Arrays.asList(values))
                        .build();
            } else {
                queryConfig = QueryJobConfiguration.newBuilder(sql).build();
            }

            long start = System.nanoTime();
            Job queryJob = client().create(JobInfo.newBuilder(queryConfig).build());
            queryJob = queryJob.waitFor();
            long duration = System.nanoTime() - start;

            if (queryJob.getStatus().getError() != null) {
                throw new SQLException("Query error: " + queryJob.getStatus().getError().getMessage());
            }

            TableResult result = queryJob.getQueryResults();

            List<String> columns = new ArrayList<>();
            for (com.google.cloud.bigquery.Field field : result.getSchema().getFields()) {
                columns.add(field.getName());
            }

            List<Map<String, Object>> rows = new ArrayList<>();
            for (FieldValueList row : result.iterateAll()) {
                Map<String, Object> rowMap = new LinkedHashMap<>();
                for (int i = 0; i < columns.size(); i++) {
                    FieldValue val = row.get(i);
                    rowMap.put(columns.get(i), val.getValue());
                }
                rows.add(rowMap);
            }

            Map<String, Object> resultMap = new LinkedHashMap<>();
            resultMap.put("columns", columns);
            resultMap.put("rows", rows);
            resultMap.put("rowCount", rows.size());
            resultMap.put("durationMs", duration / 1_000_000.0);
            return resultMap;
        } catch (SQLException e) {
            throw e;
        } catch (Exception e) {
            throw new SQLException("Query error: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> getDatabaseInfo() throws SQLException {
        try {
            String prj = projectId();
            BigQuery client = client();
            Map<String, Object> info = new LinkedHashMap<>();
            info.put("type", "bigquery");
            info.put("host", prj);
            info.put("port", 0);
            info.put("database", prj);
            info.put("user", "");
            info.put("version", client.getOptions().getHost());
            return info;
        } catch (Exception e) {
            throw new SQLException("Error getting database info: " + e.getMessage(), e);
        }
    }
}
