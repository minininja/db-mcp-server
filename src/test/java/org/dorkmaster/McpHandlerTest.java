package org.dorkmaster;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.dorkmaster.provider.DatabaseProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.sql.SQLException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class McpHandlerTest {

    private final ObjectMapper json = new ObjectMapper();
    private McpHandler handler;

    @BeforeEach
    void setUp() {
        DatabaseProvider stubProvider = new DatabaseProvider() {
            @Override
            public void initialize(DatabaseConfig config) {}

            @Override
            public List<Map<String, Object>> listDatabases() {
                return List.of(
                        Map.of("name", "testdb"),
                        Map.of("name", "analytics"));
            }

            @Override
            public List<Map<String, Object>> listTables() {
                return List.of(
                        Map.of("name", "users", "comment", "User accounts"),
                        Map.of("name", "orders", "comment", "Customer orders"));
            }

            @Override
            public List<Map<String, Object>> describeTable(String tableName) {
                if ("unknown".equals(tableName)) return List.of();

                Map<String, Object> c1 = new LinkedHashMap<>();
                c1.put("name", "id");
                c1.put("type", "INT");
                c1.put("nullable", "NO");
                c1.put("default", null);
                c1.put("key", "PRI");
                c1.put("extra", "");
                c1.put("comment", "");

                Map<String, Object> c2 = new LinkedHashMap<>();
                c2.put("name", "name");
                c2.put("type", "VARCHAR(100)");
                c2.put("nullable", "YES");
                c2.put("default", "hello");
                c2.put("key", "");
                c2.put("extra", "DEFAULT_GENERATED");
                c2.put("comment", "Full name");

                return List.of(c1, c2);
            }

            @Override
            public Map<String, Object> runQuery(String sql, List<Object> params) {
                if (sql.contains("FAIL")) throw new RuntimeException("Query failed");
                return Map.of(
                        "columns", List.of("id", "label"),
                        "rows", List.of(
                                Map.of("id", 1, "label", "Alpha"),
                                Map.of("id", 2, "label", "Beta")),
                        "rowCount", 2,
                        "durationMs", 1.5);
            }

            @Override
            public Map<String, Object> getDatabaseInfo() {
                return Map.of(
                        "type", "mysql", "host", "localhost", "port", 3306,
                        "database", "test", "user", "root", "version", "8.0.0");
            }
        };

        handler = new McpHandler(new DbService(stubProvider));
    }

    // --- helpers ---

    private void assertIsErrorResponse(String response) throws Exception {
        JsonNode node = json.readTree(response);
        assertTrue(isError(node), "Expected an error response: " + response);
    }

    private boolean isError(JsonNode node) {
        if (node.has("error") && node.get("error") != null) return true;
        if (node.has("result") && node.get("result").has("isError")
                && node.get("result").get("isError").asBoolean()) return true;
        return false;
    }

    private String textFromResult(String response) throws Exception {
        JsonNode node = json.readTree(response);
        JsonNode result = node.get("result");
        if (result.has("contents")) {
            return result.get("contents").get(0).get("text").asText();
        }
        return result.get("content").get(0).get("text").asText();
    }

    // --- Error handling ---

    @Test
    void dispatchInvalidJsonReturnsParseError() throws Exception {
        String response = handler.dispatch("{invalid}");
        var node = json.readTree(response);
        assertEquals(-32700, node.get("error").get("code").asInt());
    }

    @Test
    void dispatchUnknownMethodReturnsError() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"bogus\"}");
        var node = json.readTree(response);
        assertEquals(-32601, node.get("error").get("code").asInt());
    }

    // --- initialize ---

    @Test
    void dispatchInitializeReturnsCapabilities() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"initialize\"}");
        var node = json.readTree(response);
        assertEquals("2024-11-05", node.get("result").get("protocolVersion").asText());
        assertTrue(node.get("result").get("capabilities").has("tools"));
        assertTrue(node.get("result").get("capabilities").has("resources"));
        assertEquals("db-mcp-server", node.get("result").get("serverInfo").get("name").asText());
    }

    @Test
    void dispatchInitializedNotificationReturnsEmpty() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}");
        assertEquals("", response);
    }

    // --- tools/list ---

    @Test
    void dispatchToolsListReturnsToolDefinitions() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"tools/list\"}");
        var node = json.readTree(response);
        var tools = node.get("result").get("tools");
        assertTrue(tools.isArray());

        Set<String> names = new HashSet<>();
        for (var t : tools) names.add(t.get("name").asText());
        assertTrue(names.containsAll(Set.of("list_databases", "list_tables", "describe_table", "run_query", "get_database_info")));

        for (var t : tools) {
            assertTrue(t.has("inputSchema"), t.get("name") + " missing inputSchema");
        }
    }

    // --- tools/call : list_databases ---

    @Test
    void dispatchListDatabasesReturnsDatabases() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"list_databases\"}}");
        String text = textFromResult(response);
        assertTrue(text.contains("testdb"));
        assertTrue(text.contains("analytics"));
        assertTrue(text.contains("Database Name"));
    }

    // --- tools/call : list_tables ---

    @Test
    void dispatchListTablesReturnsFormattedText() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"list_tables\"}}");
        String text = textFromResult(response);
        assertTrue(text.contains("users"));
        assertTrue(text.contains("orders"));
        assertTrue(text.contains("Table Name"));
    }

    // --- tools/call : describe_table ---

    @Test
    void dispatchDescribeTableReturnsColumns() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"describe_table\",\"arguments\":{\"table_name\":\"users\"}}}");
        String text = textFromResult(response);
        assertTrue(text.contains("id"));
        assertTrue(text.contains("name"));
        assertTrue(text.contains("VARCHAR"));
    }

    @Test
    void dispatchDescribeTableMissingArgReturnsError() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"describe_table\",\"arguments\":{}}}");
        assertIsErrorResponse(response);
    }

    @Test
    void dispatchDescribeTableUnknownTableReturnsEmpty() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"describe_table\",\"arguments\":{\"table_name\":\"unknown\"}}}");
        String text = textFromResult(response);
        assertTrue(text.contains("not found"));
    }

    // --- tools/call : run_query ---

    @Test
    void dispatchRunQueryReturnsResults() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"run_query\",\"arguments\":{\"sql\":\"SELECT * FROM t\"}}}");
        String text = textFromResult(response);
        assertTrue(text.contains("Alpha"));
        assertTrue(text.contains("Beta"));
        assertTrue(text.contains("2 rows"));
    }

    @Test
    void dispatchRunQueryMissingSqlReturnsError() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"run_query\",\"arguments\":{}}}");
        assertIsErrorResponse(response);
    }

    @Test
    void dispatchRunQueryWithParams() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"run_query\",\"arguments\":{\"sql\":\"SELECT * FROM t WHERE id = ?\",\"params\":[1]}}}");
        var node = json.readTree(response);
        assertFalse(node.get("result").get("isError").asBoolean());
    }

    // --- tools/call : get_database_info ---

    @Test
    void dispatchDatabaseInfoReturnsInfo() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"get_database_info\"}}");
        String text = textFromResult(response);
        assertTrue(text.contains("mysql"));
        assertTrue(text.contains("localhost"));
        assertTrue(text.contains("8.0.0"));
    }

    // --- tools/call : unknown tool ---

    @Test
    void dispatchUnknownToolReturnsError() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"xyz\"}}");
        assertIsErrorResponse(response);
    }

    // --- tools/call : database error ---

    @Test
    void dispatchRunQueryReturnsErrorOnFailure() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"run_query\",\"arguments\":{\"sql\":\"FAIL\"}}}");
        var node = json.readTree(response);
        assertTrue(node.get("result").get("isError").asBoolean());
        String text = node.get("result").get("content").get(0).get("text").asText();
        assertTrue(text.contains("Error:"));
    }

    // --- resources/list ---

    @Test
    void dispatchResourcesListReturnsResources() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"resources/list\"}");
        var node = json.readTree(response);
        var resources = node.get("result").get("resources");
        assertTrue(resources.isArray());
        Set<String> uris = new HashSet<>();
        for (var r : resources) uris.add(r.get("uri").asText());
        assertTrue(uris.containsAll(Set.of("db://tables", "db://info")));
    }

    // --- resources/read ---

    @Test
    void dispatchResourcesReadTables() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"resources/read\",\"params\":{\"uri\":\"db://tables\"}}");
        String text = textFromResult(response);
        assertTrue(text.contains("users"));
        assertTrue(text.contains("orders"));
    }

    @Test
    void dispatchResourcesReadInfo() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"resources/read\",\"params\":{\"uri\":\"db://info\"}}");
        String text = textFromResult(response);
        assertTrue(text.contains("mysql"));
    }

    @Test
    void dispatchResourcesReadTableSchema() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"resources/read\",\"params\":{\"uri\":\"db://table/users\"}}");
        String text = textFromResult(response);
        assertTrue(text.contains("id: INT"));
    }

    @Test
    void dispatchResourcesReadMissingUriReturnsError() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"resources/read\",\"params\":{}}");
        assertIsErrorResponse(response);
    }

    @Test
    void dispatchResourcesReadUnknownUriReturnsError() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"resources/read\",\"params\":{\"uri\":\"db://bogus\"}}");
        assertIsErrorResponse(response);
    }

    // --- tools/call : null params ---

    @Test
    void dispatchToolsCallNullParamsReturnsError() throws Exception {
        String response = handler.dispatch("{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"method\":\"tools/call\"}");
        var node = json.readTree(response);
        assertEquals(-32602, node.get("error").get("code").asInt());
    }
}
