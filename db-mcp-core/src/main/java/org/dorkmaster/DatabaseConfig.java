package org.dorkmaster;

import java.util.Map;

public record DatabaseConfig(
    String type,
    String host,
    int port,
    String database,
    String user,
    String password,
    String schema,
    boolean dangerous
) {
    public DatabaseConfig {
        if (schema == null) schema = "";
    }

    public static DatabaseConfig fromEnv() {
        return fromMap(System.getenv());
    }

    public static DatabaseConfig fromMap(Map<String, String> vars) {
        String type = vars.getOrDefault("DB_TYPE", "postgres");
        String host = vars.getOrDefault("DB_HOST", "localhost");
        int port = intFromMap(vars, "DB_PORT", 0);
        String database = vars.getOrDefault("DB_NAME", "");
        String user = vars.getOrDefault("DB_USER", "");
        String password = vars.getOrDefault("DB_PASSWORD", "");
        String schema = vars.getOrDefault("DB_SCHEMA", "");
        boolean dangerous = "true".equalsIgnoreCase(vars.getOrDefault("DB_DANGEROUS", "false"));
        return new DatabaseConfig(type, host, port, database, user, password, schema, dangerous);
    }

    public DatabaseConfig withProviderDefaults(DatabaseProvider provider) {
        return new DatabaseConfig(
            type != null ? type : provider.type(),
            host != null ? host : "localhost",
            port > 0 ? port : provider.defaultPort(),
            !database.isBlank() ? database : provider.defaultDatabase(),
            !user.isBlank() ? user : provider.defaultUser(),
            password,
            resolveSchema(provider),
            dangerous
        );
    }

    private String resolveSchema(DatabaseProvider provider) {
        if (schema != null && !schema.isBlank()) return schema;
        String defaultSchema = provider.defaultSchema();
        if (defaultSchema != null) return defaultSchema;
        String t = type;
        if (t.equals("oracle") || t.equals("db2") || t.equals("hana")) {
            return user.toUpperCase();
        }
        return database;
    }

    private static int intFromMap(Map<String, String> vars, String key, int fallback) {
        String val = vars.get(key);
        if (val != null && !val.isBlank()) {
            try { return Integer.parseInt(val); }
            catch (NumberFormatException ignored) {}
        }
        return fallback;
    }
}
