package org.dorkmaster;

import org.dorkmaster.provider.DatabaseProvider;
import org.dorkmaster.provider.MssqlProvider;
import org.dorkmaster.provider.MysqlProvider;
import org.dorkmaster.provider.PostgresProvider;

public enum DatabaseType {
    MYSQL,
    MARIADB,
    POSTGRES,
    MSSQL;

    public static DatabaseType fromString(String s) {
        if (s == null || s.isBlank()) return POSTGRES;
        return switch (s.toLowerCase()) {
            case "mysql" -> MYSQL;
            case "mariadb" -> MARIADB;
            case "postgres", "postgresql", "pgsql" -> POSTGRES;
            case "mssql", "sqlserver", "sql_server", "microsoft sql server" -> MSSQL;
            default -> throw new IllegalArgumentException("Unsupported database type: " + s);
        };
    }

    public DatabaseProvider provider() {
        return switch (this) {
            case MYSQL, MARIADB -> new MysqlProvider();
            case POSTGRES -> new PostgresProvider();
            case MSSQL -> new MssqlProvider();
        };
    }

    public String driverClass() {
        return switch (this) {
            case MYSQL -> "com.mysql.cj.jdbc.Driver";
            case MARIADB -> "org.mariadb.jdbc.Driver";
            case POSTGRES -> "org.postgresql.Driver";
            case MSSQL -> "com.microsoft.sqlserver.jdbc.SQLServerDriver";
        };
    }

    public int defaultPort() {
        return switch (this) {
            case MYSQL, MARIADB -> 3306;
            case POSTGRES -> 5432;
            case MSSQL -> 1433;
        };
    }

    public String defaultUser() {
        return switch (this) {
            case MYSQL, MARIADB -> "root";
            case POSTGRES -> "postgres";
            case MSSQL -> "sa";
        };
    }

    public String defaultDatabase() {
        return switch (this) {
            case MYSQL, MARIADB -> "mysql";
            case POSTGRES -> "postgres";
            case MSSQL -> "master";
        };
    }

    public String jdbcUrl(String host, int port, String database) {
        return switch (this) {
            case MYSQL -> String.format("jdbc:mysql://%s:%d/%s", host, port, database);
            case MARIADB -> String.format("jdbc:mariadb://%s:%d/%s", host, port, database);
            case POSTGRES -> String.format("jdbc:postgresql://%s:%d/%s", host, port, database);
            case MSSQL -> String.format("jdbc:sqlserver://%s:%d;databaseName=%s;encrypt=false;trustServerCertificate=true", host, port, database);
        };
    }
}
