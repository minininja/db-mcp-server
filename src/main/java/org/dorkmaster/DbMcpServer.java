package org.dorkmaster;

public class DbMcpServer {
    public static void main(String[] args) {
        DatabaseConfig config;
        try {
            config = DatabaseConfig.fromEnv();
        } catch (IllegalArgumentException e) {
            System.err.println("Configuration error: " + e.getMessage());
            System.err.println();
            System.err.println("Usage: Set the following environment variables:");
            System.err.println("  DB_TYPE      Database type: mysql, mariadb, or postgres (default: postgres)");
            System.err.println("  DB_HOST      Database host (default: localhost)");
            System.err.println("  DB_PORT      Database port (default: 3306 for mysql/mariadb, 5432 for postgres)");
            System.err.println("  DB_NAME      Database name (default: mysql for mysql/mariadb, postgres for postgres)");
            System.err.println("  DB_USER      Database user (default: root for mysql/mariadb, postgres for postgres)");
            System.err.println("  DB_PASSWORD  Database password (default: empty)");
            System.exit(1);
            return;
        }

        System.err.println("Starting db-mcp-server...");
        System.err.println("  Type:     " + config.type());
        System.err.println("  Host:     " + config.host());
        System.err.println("  Port:     " + config.port());
        System.err.println("  Database: " + config.database());
        System.err.println("  User:     " + config.user());

        DbService dbService = new DbService(config);
        McpHandler handler = new McpHandler(dbService);
        handler.run();
    }
}
