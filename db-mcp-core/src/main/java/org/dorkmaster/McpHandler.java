package org.dorkmaster;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.*;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class McpHandler {
    private final ObjectMapper json = new ObjectMapper();
    private final DbService dbService;
    private final boolean dangerous;

    public McpHandler(DbService dbService, boolean dangerous) {
        this.dbService = dbService;
        this.dangerous = dangerous;
    }

    public void run() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
             PrintWriter writer = new PrintWriter(new OutputStreamWriter(System.out, "UTF-8"))) {

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String response = dispatch(line);
                writer.println(response);
                writer.flush();
            }
        } catch (IOException e) {
            System.err.println("Fatal I/O error: " + e.getMessage());
        }
    }

    String dispatch(String requestLine) {
        try {
            ObjectNode request = (ObjectNode) json.readTree(requestLine);
            String id = request.has("id") ? request.get("id").asText() : null;
            String method = request.has("method") ? request.get("method").asText() : "";
            ObjectNode params = request.has("params") ? (ObjectNode) request.get("params") : null;

            return switch (method) {
                case "initialize" -> handleInitialize(id, params);
                case "notifications/initialized" -> "";
                case "tools/list" -> handleToolsList(id);
                case "tools/call" -> handleToolsCall(id, params);
                case "resources/list" -> handleResourcesList(id);
                case "resources/read" -> handleResourcesRead(id, params);
                default -> errorResponse(id, -32601, "Method not found: " + method);
            };
        } catch (Exception e) {
            return errorResponse(null, -32700, "Parse error: " + e.getMessage());
        }
    }

    private String handleInitialize(String id, ObjectNode params) {
        ObjectNode result = json.createObjectNode();
        result.put("protocolVersion", "2024-11-05");

        ObjectNode capabilities = json.createObjectNode();
        capabilities.set("tools", json.createObjectNode());
        capabilities.set("resources", json.createObjectNode());
        result.set("capabilities", capabilities);

        ObjectNode serverInfo = json.createObjectNode();
        serverInfo.put("name", "db-mcp-server");
        serverInfo.put("version", "1.0.0");
        result.set("serverInfo", serverInfo);

        return successResponse(id, result);
    }

    private String handleToolsList(String id) {
        ArrayNode tools = json.createArrayNode();

        if (dbService.supportsIntrospection()) {
            ObjectNode listDatabases = json.createObjectNode();
            listDatabases.put("name", "list_databases");
            listDatabases.put("description", "List all databases on the connected server");
            ObjectNode listDatabasesSchema = json.createObjectNode();
            listDatabasesSchema.put("type", "object");
            listDatabasesSchema.set("properties", json.createObjectNode());
            listDatabasesSchema.set("required", json.createArrayNode());
            listDatabases.set("inputSchema", listDatabasesSchema);
            tools.add(listDatabases);

            ObjectNode listTables = json.createObjectNode();
            listTables.put("name", "list_tables");
            listTables.put("description", "List all tables in the database with their comments");
            ObjectNode listTablesSchema = json.createObjectNode();
            listTablesSchema.put("type", "object");
            listTablesSchema.set("properties", json.createObjectNode());
            listTablesSchema.set("required", json.createArrayNode());
            listTables.set("inputSchema", listTablesSchema);
            tools.add(listTables);

            ObjectNode describeTable = json.createObjectNode();
            describeTable.put("name", "describe_table");
            describeTable.put("description", "Get column information for a specific table");
            ObjectNode describeSchema = json.createObjectNode();
            describeSchema.put("type", "object");
            ObjectNode describeProps = json.createObjectNode();
            ObjectNode tableNameProp = json.createObjectNode();
            tableNameProp.put("type", "string");
            tableNameProp.put("description", "Name of the table to describe");
            describeProps.set("table_name", tableNameProp);
            describeSchema.set("properties", describeProps);
            ArrayNode describeRequired = json.createArrayNode();
            describeRequired.add("table_name");
            describeSchema.set("required", describeRequired);
            describeTable.set("inputSchema", describeSchema);
            tools.add(describeTable);
        }

        ObjectNode runQuery = json.createObjectNode();
        runQuery.put("name", "run_query");
        runQuery.put("description", "Execute a read-only SQL query (SELECT, EXPLAIN, DESCRIBE, SHOW, WITH)");
        ObjectNode querySchema = json.createObjectNode();
        querySchema.put("type", "object");
        ObjectNode queryProps = json.createObjectNode();

        ObjectNode sqlProp = json.createObjectNode();
        sqlProp.put("type", "string");
        sqlProp.put("description", "The SQL query to execute");
        queryProps.set("sql", sqlProp);

        ObjectNode paramsProp = json.createObjectNode();
        paramsProp.put("type", "array");
        paramsProp.put("description", "Optional positional parameters for the query");
        paramsProp.set("items", json.createObjectNode());
        queryProps.set("params", paramsProp);

        querySchema.set("properties", queryProps);
        ArrayNode queryRequired = json.createArrayNode();
        queryRequired.add("sql");
        querySchema.set("required", queryRequired);
        runQuery.set("inputSchema", querySchema);
        tools.add(runQuery);

        ObjectNode dbInfo = json.createObjectNode();
        dbInfo.put("name", "get_database_info");
        dbInfo.put("description", "Get information about the connected database");
        ObjectNode dbInfoSchema = json.createObjectNode();
        dbInfoSchema.put("type", "object");
        dbInfoSchema.set("properties", json.createObjectNode());
        dbInfoSchema.set("required", json.createArrayNode());
        dbInfo.set("inputSchema", dbInfoSchema);
        tools.add(dbInfo);

        if (dangerous) {
            ObjectNode runQueryWrite = json.createObjectNode();
            runQueryWrite.put("name", "run_query_write");
            runQueryWrite.put("description", "Execute a write SQL query (INSERT, UPDATE, DELETE, CREATE, DROP, ALTER). DANGEROUS: this can modify data!");
            ObjectNode writeSchema = json.createObjectNode();
            writeSchema.put("type", "object");
            ObjectNode writeProps = json.createObjectNode();

            ObjectNode writeSqlProp = json.createObjectNode();
            writeSqlProp.put("type", "string");
            writeSqlProp.put("description", "The SQL query to execute (can be INSERT, UPDATE, DELETE, CREATE, etc.)");
            writeProps.set("sql", writeSqlProp);

            ObjectNode writeParamsProp = json.createObjectNode();
            writeParamsProp.put("type", "array");
            writeParamsProp.put("description", "Optional positional parameters for the query");
            writeParamsProp.set("items", json.createObjectNode());
            writeProps.set("params", writeParamsProp);

            writeSchema.set("properties", writeProps);
            ArrayNode writeRequired = json.createArrayNode();
            writeRequired.add("sql");
            writeSchema.set("required", writeRequired);
            runQueryWrite.set("inputSchema", writeSchema);
            tools.add(runQueryWrite);
        }

        ObjectNode result = json.createObjectNode();
        result.set("tools", tools);
        return successResponse(id, result);
    }

    private String handleToolsCall(String id, ObjectNode params) {
        if (params == null) {
            return errorResponse(id, -32602, "Invalid params");
        }

        String name = params.has("name") ? params.get("name").asText() : "";
        ObjectNode arguments = params.has("arguments") ? (ObjectNode) params.get("arguments") : json.createObjectNode();

        try {
            return switch (name) {
                case "list_databases" -> {
                    if (!dbService.supportsIntrospection())
                        yield toolError(id, "This database type does not support listing databases");
                    yield callListDatabases(id);
                }
                case "list_tables" -> {
                    if (!dbService.supportsIntrospection())
                        yield toolError(id, "This database type does not support listing tables");
                    yield callListTables(id);
                }
                case "describe_table" -> {
                    if (!dbService.supportsIntrospection())
                        yield toolError(id, "This database type does not support describing tables");
                    yield callDescribeTable(id, arguments);
                }
                case "run_query" -> callRunQuery(id, arguments);
                case "run_query_write" -> callRunQuery(id, arguments);
                case "get_database_info" -> callDatabaseInfo(id);
                default -> errorResponse(id, -32602, "Unknown tool: " + name);
            };
        } catch (SQLException e) {
            return toolError(id, "Database error: " + e.getMessage());
        } catch (Exception e) {
            return toolError(id, "Error: " + e.getMessage());
        }
    }

    private String callListDatabases(String id) throws SQLException {
        List<Map<String, Object>> databases = dbService.listDatabases();
        StringBuilder sb = new StringBuilder();
        if (databases.isEmpty()) {
            sb.append("No databases found.");
        } else {
            sb.append(String.format("%-30s\n", "Database Name"));
            sb.append("-".repeat(32)).append("\n");
            for (Map<String, Object> db : databases) {
                sb.append(String.format("%-30s\n", db.get("name")));
            }
        }
        return textResult(id, sb.toString());
    }

    private String callListTables(String id) throws SQLException {
        List<Map<String, Object>> tables = dbService.listTables();
        StringBuilder sb = new StringBuilder();
        if (tables.isEmpty()) {
            sb.append("No tables found.");
        } else {
            sb.append(String.format("%-30s %s\n", "Table Name", "Comment"));
            sb.append("-".repeat(60)).append("\n");
            for (Map<String, Object> t : tables) {
                String comment = t.get("comment") != null ? (String) t.get("comment") : "";
                sb.append(String.format("%-30s %s\n", t.get("name"), comment));
            }
        }
        return textResult(id, sb.toString());
    }

    private String callDescribeTable(String id, ObjectNode args) throws SQLException {
        if (!args.has("table_name") || args.get("table_name").asText().isBlank()) {
            return errorResponse(id, -32602, "Missing required argument: table_name");
        }
        String tableName = args.get("table_name").asText();
        List<Map<String, Object>> columns = dbService.describeTable(tableName);

        if (columns.isEmpty()) {
            return textResult(id, "Table '" + tableName + "' not found or has no columns.");
        }

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-25s %-20s %-8s %-15s %-5s %s\n",
                "Column", "Type", "Nullable", "Default", "Key", "Extra"));
        sb.append("-".repeat(104)).append("\n");
        for (Map<String, Object> col : columns) {
            sb.append(String.format("%-25s %-20s %-8s %-15s %-5s %s\n",
                    col.get("name"),
                    col.get("type"),
                    col.get("nullable"),
                    col.get("default") != null ? col.get("default") : "",
                    col.get("key") != null ? col.get("key") : "",
                    col.get("extra") != null ? col.get("extra") : ""));
        }
        return textResult(id, sb.toString());
    }

    private String callRunQuery(String id, ObjectNode args) throws SQLException {
        if (!args.has("sql") || args.get("sql").asText().isBlank()) {
            return errorResponse(id, -32602, "Missing required argument: sql");
        }
        String sql = args.get("sql").asText();
        List<Object> params = null;
        if (args.has("params") && !args.get("params").isNull()) {
            params = json.convertValue(args.get("params"),
                    json.getTypeFactory().constructCollectionType(List.class, Object.class));
        }

        Map<String, Object> result = dbService.runQuery(sql, params);

        StringBuilder sb = new StringBuilder();
        @SuppressWarnings("unchecked")
        List<String> columns = (List<String>) result.get("columns");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) result.get("rows");

        if (columns.isEmpty()) {
            sb.append("Query returned no columns.\n");
        } else {
            List<Integer> widths = columns.stream()
                    .map(c -> Math.max(c.length(), 20))
                    .toList();
            int totalWidth = widths.stream().reduce(columns.size() - 1, (a, w) -> a + w + 2);
            sb.append("-".repeat(totalWidth)).append("\n");
            for (int i = 0; i < columns.size(); i++) {
                sb.append(String.format("%-" + widths.get(i) + "s  ", columns.get(i)));
            }
            sb.append("\n").append("-".repeat(totalWidth)).append("\n");
            for (Map<String, Object> row : rows) {
                for (int i = 0; i < columns.size(); i++) {
                    Object val = row.get(columns.get(i));
                    String display = val != null ? val.toString() : "NULL";
                    sb.append(String.format("%-" + widths.get(i) + "s  ", display));
                }
                sb.append("\n");
            }
        }

        double durationMs = (double) result.get("durationMs");
        sb.append("\n").append(result.get("rowCount")).append(" rows in ")
                .append(String.format("%.1f", durationMs)).append(" ms");
        return textResult(id, sb.toString());
    }

    private String callDatabaseInfo(String id) throws SQLException {
        Map<String, Object> info = dbService.getDatabaseInfo();
        StringBuilder sb = new StringBuilder();
        sb.append("Database Information\n");
        sb.append("-".repeat(40)).append("\n");
        sb.append(String.format("%-12s %s\n", "Type:", info.get("type")));
        sb.append(String.format("%-12s %s:%d\n", "Host:", info.get("host"), info.get("port")));
        sb.append(String.format("%-12s %s\n", "Database:", info.get("database")));
        sb.append(String.format("%-12s %s\n", "User:", info.get("user")));
        sb.append(String.format("%-12s %s\n", "Version:", info.get("version")));
        return textResult(id, sb.toString());
    }

    private String handleResourcesList(String id) {
        ArrayNode resources = json.createArrayNode();

        if (dbService.supportsIntrospection()) {
            ObjectNode allTables = json.createObjectNode();
            allTables.put("uri", "db://tables");
            allTables.put("name", "All Tables");
            allTables.put("mimeType", "text/plain");
            allTables.put("description", "List of all tables in the database");
            resources.add(allTables);
        }

        ObjectNode dbInfo = json.createObjectNode();
        dbInfo.put("uri", "db://info");
        dbInfo.put("name", "Database Info");
        dbInfo.put("mimeType", "text/plain");
        dbInfo.put("description", "Information about the connected database");
        resources.add(dbInfo);

        ObjectNode result = json.createObjectNode();
        result.set("resources", resources);
        return successResponse(id, result);
    }

    private String handleResourcesRead(String id, ObjectNode params) {
        if (params == null || !params.has("uri")) {
            return errorResponse(id, -32602, "Missing uri parameter");
        }
        String uri = params.get("uri").asText();

        try {
            String text;
            switch (uri) {
                case "db://tables" -> {
                    if (!dbService.supportsIntrospection())
                        return errorResponse(id, -32602, "This database type does not support listing tables");
                    List<Map<String, Object>> tables = dbService.listTables();
                    StringBuilder sb = new StringBuilder();
                    for (Map<String, Object> t : tables) {
                        sb.append(t.get("name")).append("\n");
                    }
                    text = sb.toString();
                }
                case "db://info" -> {
                    Map<String, Object> info = dbService.getDatabaseInfo();
                    text = info.toString();
                }
                default -> {
                    if (uri.startsWith("db://table/")) {
                        if (!dbService.supportsIntrospection())
                            return errorResponse(id, -32602, "This database type does not support describing tables");
                        String tableName = uri.substring("db://table/".length());
                        List<Map<String, Object>> columns = dbService.describeTable(tableName);
                        StringBuilder sb = new StringBuilder();
                        for (Map<String, Object> col : columns) {
                            sb.append(col.get("name")).append(": ").append(col.get("type")).append("\n");
                        }
                        text = sb.toString();
                    } else {
                        return errorResponse(id, -32602, "Unknown resource: " + uri);
                    }
                }
            }

            ObjectNode result = json.createObjectNode();
            ArrayNode contents = json.createArrayNode();
            ObjectNode content = json.createObjectNode();
            content.put("uri", uri);
            content.put("mimeType", "text/plain");
            content.put("text", text);
            contents.add(content);
            result.set("contents", contents);
            return successResponse(id, result);
        } catch (SQLException e) {
            return toolError(id, "Database error: " + e.getMessage());
        }
    }

    private String successResponse(String id, ObjectNode result) {
        ObjectNode response = json.createObjectNode();
        response.put("jsonrpc", "2.0");
        if (id != null) response.put("id", id);
        response.set("result", result);
        return writeToString(response);
    }

    private String errorResponse(String id, int code, String message) {
        ObjectNode response = json.createObjectNode();
        response.put("jsonrpc", "2.0");
        if (id != null) response.put("id", id);
        ObjectNode error = json.createObjectNode();
        error.put("code", code);
        error.put("message", message);
        response.set("error", error);
        return writeToString(response);
    }

    private String toolError(String id, String message) {
        ObjectNode result = json.createObjectNode();
        ArrayNode content = json.createArrayNode();
        ObjectNode textContent = json.createObjectNode();
        textContent.put("type", "text");
        textContent.put("text", message);
        content.add(textContent);
        result.set("content", content);
        result.put("isError", true);
        return successResponse(id, result);
    }

    private String textResult(String id, String text) {
        ObjectNode result = json.createObjectNode();
        ArrayNode content = json.createArrayNode();
        ObjectNode textContent = json.createObjectNode();
        textContent.put("type", "text");
        textContent.put("text", text);
        content.add(textContent);
        result.set("content", content);
        result.put("isError", false);
        return successResponse(id, result);
    }

    private String writeToString(ObjectNode node) {
        try {
            return json.writeValueAsString(node);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }
}
