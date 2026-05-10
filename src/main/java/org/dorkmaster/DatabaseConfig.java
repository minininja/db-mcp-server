package org.dorkmaster;

import java.util.Map;

public record DatabaseConfig(
    DatabaseType type,
    String host,
    int port,
    String database,
    String user,
    String password,
    String schema
) {
    public DatabaseConfig(DatabaseType type, String host, int port, String database, String user, String password) {
        this(type, host, port, database, user, password, null);
    }

    public static DatabaseConfig fromEnv() {
        return fromMap(System.getenv());
    }

    public static DatabaseConfig fromMap(Map<String, String> vars) {
        DatabaseType type = DatabaseType.fromString(vars.get("DB_TYPE"));
        String host = vars.getOrDefault("DB_HOST", "localhost");
        int port = intFromMap(vars, "DB_PORT", type.defaultPort());
        String database = vars.getOrDefault("DB_NAME", type.defaultDatabase());
        String user = vars.getOrDefault("DB_USER", type.defaultUser());
        String password = vars.getOrDefault("DB_PASSWORD", "");
        String schema = vars.getOrDefault("DB_SCHEMA", "");
        return new DatabaseConfig(type, host, port, database, user, password, schema);
    }

    public String schema() {
        if (schema != null && !schema.isBlank()) {
            return schema;
        }
        String defaultSchema = type.defaultSchema();
        if (defaultSchema != null) {
            return defaultSchema;
        }
        if (type == DatabaseType.ORACLE) {
            return user.toUpperCase();
        }
        return database;
    }

    private static int intFromMap(Map<String, String> vars, String key, int fallback) {
        String val = vars.get(key);
        if (val != null && !val.isBlank()) {
            try {
                return Integer.parseInt(val);
            } catch (NumberFormatException ignored) {}
        }
        return fallback;
    }

    public String jdbcUrl() {
        return type.jdbcUrl(host, port, database);
    }

    public String driverClass() {
        return type.driverClass();
    }
}
