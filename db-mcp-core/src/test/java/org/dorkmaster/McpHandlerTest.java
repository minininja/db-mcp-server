package org.dorkmaster;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class McpHandlerTest {

    private final ObjectMapper json = new ObjectMapper();

    private McpHandler handlerWithMock() {
        DatabaseProvider mock = new DatabaseProvider() {
            @Override public String type() { return "mock"; }
            @Override public int defaultPort() { return 0; }
            @Override public String defaultUser() { return ""; }
            @Override public String defaultDatabase() { return ""; }
            @Override public void initialize(DatabaseConfig c) {}
            @Override public List<Map<String, Object>> listTables() {
                return List.of(Map.of("name", "users", "comment", "user table"));
            }
            @Override public List<Map<String, Object>> describeTable(String t) {
                return List.of(Map.of("name", "id", "type", "int", "nullable", "NO"));
            }
            @Override public Map<String, Object> runQuery(String s, List<Object> p) {
                Map<String, Object> r = new java.util.LinkedHashMap<>();
                r.put("columns", List.of("id", "name"));
                r.put("rows", List.of(Map.of("id", 1, "name", "Alice")));
                r.put("rowCount", 1);
                r.put("durationMs", 1.0);
                return r;
            }
            @Override public Map<String, Object> getDatabaseInfo() {
                Map<String, Object> i = new java.util.LinkedHashMap<>();
                i.put("type", "mock");
                i.put("version", "1.0");
                return i;
            }
        };
        return new McpHandler(new DbService(mock), false);
    }

    private McpHandler handlerWithoutIntrospection() {
        DatabaseProvider mock = new DatabaseProvider() {
            @Override public String type() { return "byo"; }
            @Override public int defaultPort() { return 0; }
            @Override public String defaultUser() { return ""; }
            @Override public String defaultDatabase() { return ""; }
            @Override public void initialize(DatabaseConfig c) {}
            @Override public boolean supportsIntrospection() { return false; }
            @Override public List<Map<String, Object>> listTables() throws SQLException {
                throw new SQLException("not supported");
            }
            @Override public List<Map<String, Object>> describeTable(String t) throws SQLException {
                throw new SQLException("not supported");
            }
            @Override public Map<String, Object> runQuery(String s, List<Object> p) {
                Map<String, Object> r = new java.util.LinkedHashMap<>();
                r.put("columns", List.of("id", "name"));
                r.put("rows", List.of(Map.of("id", 1, "name", "Alice")));
                r.put("rowCount", 1);
                r.put("durationMs", 1.0);
                return r;
            }
            @Override public Map<String, Object> getDatabaseInfo() {
                Map<String, Object> i = new java.util.LinkedHashMap<>();
                i.put("type", "byo");
                i.put("version", "1.0");
                return i;
            }
        };
        return new McpHandler(new DbService(mock), false);
    }

    @Test
    void testInitialize() throws Exception {
        String response = handlerWithMock().dispatch("{\"id\":\"1\",\"method\":\"initialize\",\"params\":{}}");
        ObjectNode parsed = (ObjectNode) json.readTree(response);
        assertEquals("1", parsed.get("id").asText());
        assertTrue(parsed.has("result"));
    }

    @Test
    void testToolsList() throws Exception {
        String response = handlerWithMock().dispatch("{\"id\":\"1\",\"method\":\"tools/list\",\"params\":{}}");
        ObjectNode parsed = (ObjectNode) json.readTree(response);
        assertTrue(parsed.get("result").has("tools"));
        assertEquals(5, parsed.get("result").get("tools").size());
    }

    @Test
    void testToolsListWithoutIntrospection() throws Exception {
        String response = handlerWithoutIntrospection().dispatch("{\"id\":\"1\",\"method\":\"tools/list\",\"params\":{}}");
        ObjectNode parsed = (ObjectNode) json.readTree(response);
        assertTrue(parsed.get("result").has("tools"));
        assertEquals(2, parsed.get("result").get("tools").size());
    }

    @Test
    void testToolsCallListTables() throws Exception {
        String response = handlerWithMock().dispatch(
            "{\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"list_tables\",\"arguments\":{}}}");
        ObjectNode parsed = (ObjectNode) json.readTree(response);
        assertTrue(parsed.get("result").get("content").get(0).get("text").asText().contains("users"));
    }

    @Test
    void testToolsCallListTablesWithoutIntrospection() throws Exception {
        String response = handlerWithoutIntrospection().dispatch(
            "{\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"list_tables\",\"arguments\":{}}}");
        ObjectNode parsed = (ObjectNode) json.readTree(response);
        assertTrue(parsed.get("result").get("isError").asBoolean());
        assertTrue(parsed.get("result").get("content").get(0).get("text").asText().contains("does not support"));
    }

    @Test
    void testToolsCallDescribeTable() throws Exception {
        String response = handlerWithMock().dispatch(
            "{\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"describe_table\",\"arguments\":{\"table_name\":\"users\"}}}");
        ObjectNode parsed = (ObjectNode) json.readTree(response);
        String text = parsed.get("result").get("content").get(0).get("text").asText();
        assertTrue(text.contains("id"));
        assertTrue(text.contains("int"));
    }

    @Test
    void testToolsCallDescribeTableWithoutIntrospection() throws Exception {
        String response = handlerWithoutIntrospection().dispatch(
            "{\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"describe_table\",\"arguments\":{\"table_name\":\"users\"}}}");
        ObjectNode parsed = (ObjectNode) json.readTree(response);
        assertTrue(parsed.get("result").get("isError").asBoolean());
        assertTrue(parsed.get("result").get("content").get(0).get("text").asText().contains("does not support"));
    }

    @Test
    void testToolsCallRunQuery() throws Exception {
        String response = handlerWithMock().dispatch(
            "{\"id\":\"1\",\"method\":\"tools/call\",\"params\":{\"name\":\"run_query\",\"arguments\":{\"sql\":\"SELECT * FROM users\"}}}");
        ObjectNode parsed = (ObjectNode) json.readTree(response);
        String text = parsed.get("result").get("content").get(0).get("text").asText();
        assertTrue(text.contains("Alice"));
    }

    @Test
    void testUnknownMethod() throws Exception {
        String response = handlerWithMock().dispatch("{\"id\":\"1\",\"method\":\"unknown\"}");
        ObjectNode parsed = (ObjectNode) json.readTree(response);
        assertTrue(parsed.has("error"));
        assertEquals(-32601, parsed.get("error").get("code").asInt());
    }
}
