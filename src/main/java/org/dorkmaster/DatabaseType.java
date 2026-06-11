package org.dorkmaster;

import org.dorkmaster.provider.CassandraProvider;
import org.dorkmaster.provider.DatabaseProvider;
import org.dorkmaster.provider.DuckDbProvider;
import org.dorkmaster.provider.H2Provider;
import org.dorkmaster.provider.MssqlProvider;
import org.dorkmaster.provider.MysqlProvider;
import org.dorkmaster.provider.OracleProvider;
import org.dorkmaster.provider.PostgresProvider;
import org.dorkmaster.provider.SqliteProvider;

public enum DatabaseType {
    MYSQL,
    MARIADB,
    POSTGRES,
    MSSQL,
    H2,
    ORACLE,
    CASSANDRA,
    SQLITE,
    DUCKDB;

    public static DatabaseType fromString(String s) {
        if (s == null || s.isBlank()) return POSTGRES;
        return switch (s.toLowerCase()) {
            case "mysql" -> MYSQL;
            case "mariadb" -> MARIADB;
            case "postgres", "postgresql", "pgsql" -> POSTGRES;
            case "mssql", "sqlserver", "sql_server", "microsoft sql server" -> MSSQL;
            case "h2" -> H2;
            case "oracle" -> ORACLE;
            case "cassandra", "cql" -> CASSANDRA;
            case "sqlite", "sqlite3" -> SQLITE;
            case "duckdb" -> DUCKDB;
            default -> throw new IllegalArgumentException("Unsupported database type: " + s);
        };
    }

    public DatabaseProvider provider() {
        return switch (this) {
            case MYSQL, MARIADB -> new MysqlProvider();
            case POSTGRES -> new PostgresProvider();
            case MSSQL -> new MssqlProvider();
            case H2 -> new H2Provider();
            case ORACLE -> new OracleProvider();
            case CASSANDRA -> new CassandraProvider();
            case SQLITE -> new SqliteProvider();
            case DUCKDB -> new DuckDbProvider();
        };
    }

    public String driverClass() {
        return switch (this) {
            case MYSQL -> "com.mysql.cj.jdbc.Driver";
            case MARIADB -> "org.mariadb.jdbc.Driver";
            case POSTGRES -> "org.postgresql.Driver";
            case MSSQL -> "com.microsoft.sqlserver.jdbc.SQLServerDriver";
            case H2 -> "org.h2.Driver";
            case ORACLE -> "oracle.jdbc.OracleDriver";
            case CASSANDRA -> "";
            case SQLITE -> "org.sqlite.JDBC";
            case DUCKDB -> "org.duckdb.DuckDBDriver";
        };
    }

    public int defaultPort() {
        return switch (this) {
            case MYSQL, MARIADB -> 3306;
            case POSTGRES -> 5432;
            case MSSQL -> 1433;
            case H2 -> 9092;
            case ORACLE -> 1521;
            case CASSANDRA -> 9042;
            case SQLITE -> 0;
            case DUCKDB -> 0;
        };
    }

    public String defaultUser() {
        return switch (this) {
            case MYSQL, MARIADB -> "root";
            case POSTGRES -> "postgres";
            case MSSQL -> "sa";
            case H2 -> "sa";
            case ORACLE -> "system";
            case CASSANDRA -> "cassandra";
            case SQLITE -> "";
            case DUCKDB -> "";
        };
    }

    public String defaultDatabase() {
        return switch (this) {
            case MYSQL, MARIADB -> "mysql";
            case POSTGRES -> "postgres";
            case MSSQL -> "master";
            case H2 -> "test";
            case ORACLE -> "XE";
            case CASSANDRA -> "";
            case SQLITE -> ":memory:";
            case DUCKDB -> ":memory:";
        };
    }

    public String defaultSchema() {
        return switch (this) {
            case POSTGRES -> "public";
            case MSSQL -> "dbo";
            case H2 -> "PUBLIC";
            case DUCKDB -> "main";
            default -> null;
        };
    }

    public String jdbcUrl(String host, int port, String database) {
        return switch (this) {
            case MYSQL -> String.format("jdbc:mysql://%s:%d/%s", host, port, database);
            case MARIADB -> String.format("jdbc:mariadb://%s:%d/%s", host, port, database);
            case POSTGRES -> String.format("jdbc:postgresql://%s:%d/%s", host, port, database);
            case MSSQL -> String.format("jdbc:sqlserver://%s:%d;databaseName=%s;encrypt=false;trustServerCertificate=true", host, port, database);
            case H2 -> String.format("jdbc:h2:tcp://%s:%d/%s", host, port, database);
            case ORACLE -> String.format("jdbc:oracle:thin:@%s:%d:%s", host, port, database);
            case CASSANDRA -> "";
            case SQLITE -> "jdbc:sqlite:" + database;
            case DUCKDB -> "jdbc:duckdb:" + database;
        };
    }
}
