package org.dorkmaster;

public class DbMcpServer {
    public static void main(String[] args) {
        try {
            DbService dbService = new DbService(DatabaseConfig.fromEnv());
            System.err.println("Starting db-mcp-server...");
            System.err.println("  Type:     " + dbService.type());
            System.err.println("  Host:     " + dbService.host());
            System.err.println("  Port:     " + dbService.port());
            System.err.println("  Database: " + dbService.database());
            System.err.println("  User:     " + dbService.user());
            System.err.println("  Dangerous: " + dbService.dangerous());

            McpHandler handler = new McpHandler(dbService, dbService.dangerous());
            handler.run();
        } catch (IllegalArgumentException e) {
            System.err.println("Configuration error: " + e.getMessage());
            System.err.println();
            System.err.println("Usage: Set the following environment variables:");
            System.err.println("  DB_TYPE      Database type (default: postgres)");
            System.err.println("  DB_HOST      Database host (default: localhost)");
            System.err.println("  DB_PORT      Database port (default per type)");
            System.err.println("  DB_NAME      Database name / keyspace (default per type)");
            System.err.println("  DB_USER      Database user (default per type)");
            System.err.println("  DB_PASSWORD  Database password (default: empty)");
            System.err.println();
            System.err.println("Supported types: " + String.join(", ", PluginLoader.getSupportedTypes()));
            System.exit(1);
        }
    }
}
