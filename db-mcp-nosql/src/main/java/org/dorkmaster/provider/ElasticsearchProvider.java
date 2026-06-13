package org.dorkmaster.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.http.HttpEntity;
import org.apache.http.HttpHost;
import org.apache.http.entity.ContentType;
import org.apache.http.nio.entity.NStringEntity;
import org.dorkmaster.DatabaseConfig;
import org.dorkmaster.DatabaseProvider;
import org.elasticsearch.client.*;
import java.sql.SQLException;
import java.util.*;

public class ElasticsearchProvider implements DatabaseProvider {

    private final ObjectMapper json = new ObjectMapper();
    private DatabaseConfig config;
    private RestClient restClient;

    @Override
    public String type() { return "elasticsearch"; }

    @Override
    public Set<String> aliases() { return Set.of("elastic search", "es"); }

    @Override
    public int defaultPort() { return 9200; }

    @Override
    public String defaultUser() { return ""; }

    @Override
    public String defaultDatabase() { return ""; }

    @Override
    public void initialize(DatabaseConfig config) {
        this.config = config;
    }

    private RestClient client() {
        if (restClient == null) {
            restClient = RestClient.builder(
                    new HttpHost(config.host(), config.port(), "http")
            ).build();
        }
        return restClient;
    }

    @Override
    public List<Map<String, Object>> listDatabases() throws SQLException {
        return List.of();
    }

    @Override
    public List<Map<String, Object>> listTables() throws SQLException {
        try {
            Request request = new Request("GET", "/_cat/indices?format=json");
            Response response = client().performRequest(request);
            JsonNode body = json.readTree(response.getEntity().getContent());
            List<Map<String, Object>> tables = new ArrayList<>();
            for (JsonNode index : body) {
                Map<String, Object> t = new LinkedHashMap<>();
                t.put("name", index.get("index").asText());
                t.put("comment", index.has("health") ? index.get("health").asText() : "");
                tables.add(t);
            }
            return tables;
        } catch (Exception e) {
            throw new SQLException("Error listing indices: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Map<String, Object>> describeTable(String tableName) throws SQLException {
        try {
            Request request = new Request("GET", "/" + tableName + "/_mapping");
            Response response = client().performRequest(request);
            JsonNode body = json.readTree(response.getEntity().getContent());

            List<Map<String, Object>> columns = new ArrayList<>();
            JsonNode mappings = body.get(tableName).get("mappings");
            if (mappings != null && mappings.has("properties")) {
                JsonNode properties = mappings.get("properties");
                Iterator<String> fieldNames = properties.fieldNames();
                while (fieldNames.hasNext()) {
                    String fieldName = fieldNames.next();
                    JsonNode field = properties.get(fieldName);
                    Map<String, Object> col = new LinkedHashMap<>();
                    col.put("name", fieldName);
                    col.put("type", field.has("type") ? field.get("type").asText() : "object");
                    col.put("nullable", "YES");
                    col.put("default", "");
                    col.put("key", "");
                    col.put("extra", "");
                    col.put("comment", "");
                    columns.add(col);
                }
            }
            return columns;
        } catch (Exception e) {
            throw new SQLException("Error describing index '" + tableName + "': " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> runQuery(String sql, List<Object> params) throws SQLException {
        String trimmed = sql.trim().toUpperCase();
        boolean isReadOnly = trimmed.startsWith("SELECT") || trimmed.startsWith("SHOW") || trimmed.startsWith("DESCRIBE");
        if (!isReadOnly && !config.dangerous()) {
            throw new SQLException("Only read-only queries are allowed on Elasticsearch. Set DB_DANGEROUS=true to enable writes.");
        }

        try {
            String queryJson = "{\"query\": \"" + sql.replace("\"", "\\\"") + "\"}";
            HttpEntity entity = new NStringEntity(queryJson, ContentType.APPLICATION_JSON);
            Request request = new Request("POST", "/_sql?format=json");
            request.setEntity(entity);

            long start = System.nanoTime();
            Response response = client().performRequest(request);
            long duration = System.nanoTime() - start;

            if (!isReadOnly && config.dangerous()) {
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("columns", List.of());
                result.put("rows", List.of());
                result.put("rowCount", 0);
                result.put("durationMs", duration / 1_000_000.0);
                return result;
            }

            JsonNode body = json.readTree(response.getEntity().getContent());

            List<String> columns = new ArrayList<>();
            if (body.has("columns")) {
                for (JsonNode col : body.get("columns")) {
                    columns.add(col.get("name").asText());
                }
            }

            List<Map<String, Object>> rows = new ArrayList<>();
            if (body.has("rows")) {
                for (JsonNode row : body.get("rows")) {
                    Map<String, Object> rowMap = new LinkedHashMap<>();
                    for (int i = 0; i < columns.size(); i++) {
                        JsonNode val = row.get(i);
                        rowMap.put(columns.get(i), val != null && !val.isNull() ? val.asText() : null);
                    }
                    rows.add(rowMap);
                }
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
            Request request = new Request("GET", "/");
            Response response = client().performRequest(request);
            JsonNode body = json.readTree(response.getEntity().getContent());

            Map<String, Object> info = new LinkedHashMap<>();
            info.put("type", "elasticsearch");
            info.put("host", config.host());
            info.put("port", config.port());
            info.put("database", "");
            info.put("user", "");
            info.put("version", body.get("version").get("number").asText());
            return info;
        } catch (Exception e) {
            throw new SQLException("Error getting database info: " + e.getMessage(), e);
        }
    }
}
