# DB MCP Server

MCP server for database introspection and read-only queries. Supports MySQL, MariaDB, PostgreSQL, MSSQL, H2, Oracle, Cassandra, SQLite, and DuckDB.

## Build

```bash
mvn clean install
```

The shaded JAR is at `target/db-mcp-server-1.0.0.jar`.

## Configuration

Set environment variables to configure the database connection:

| Variable      | Description                              | Default           |
|---------------|------------------------------------------|-------------------|
| `DB_TYPE`     | One of the supported types (see below)   | `postgres`        |
| `DB_HOST`     | Database host                            | `localhost`       |
| `DB_PORT`     | Database port                            | per type (below)  |
| `DB_NAME`     | Database name or keyspace                | per type (below)  |
| `DB_USER`     | Database user                            | per type (below)  |
| `DB_PASSWORD` | Database password                        | (empty)           |

### Per-type defaults

| Type       | Default Port | Default Database | Default User |
|------------|-------------|------------------|-------------|
| mysql      | 3306        | mysql            | root        |
| mariadb    | 3306        | mysql            | root        |
| postgres   | 5432        | postgres         | postgres    |
| mssql      | 1433        | master           | sa          |
| h2         | 9092        | test             | sa          |
| oracle     | 1521        | XE               | system      |
| cassandra  | 9042        | (empty)          | cassandra   |
| sqlite     | —           | :memory:         | (empty)     |
| duckdb     | —           | :memory:         | (empty)     |

## Running

```bash
java -jar target/db-mcp-server-1.0.0.jar
```

The server communicates over stdin/stdout using the MCP JSON-RPC protocol.

## MCP Setup

### Claude Code

Add to `~/.claude/commands.json` or `claude.json` in your project:

```json
{
  "mcpServers": {
    "database": {
      "command": "java",
      "args": ["-jar", "/path/to/db-mcp-server-1.0.0.jar"],
      "env": {
        "DB_TYPE": "postgres",
        "DB_HOST": "localhost",
        "DB_PORT": "5432",
        "DB_NAME": "mydb",
        "DB_USER": "myuser",
        "DB_PASSWORD": "mypass"
      }
    }
  }
}
```

### opencode

Add to `opencode.json` in your project:

```json
{
  "$schema": "https://opencode.ai/config.json",
  "mcp": {
    "database": {
      "type": "local",
      "command": ["java", "-jar", "/path/to/db-mcp-server-1.0.0.jar"],
      "enabled": true,
      "environment": {
        "DB_TYPE": "postgres",
        "DB_HOST": "localhost",
        "DB_PORT": "5432",
        "DB_NAME": "mydb",
        "DB_USER": "myuser",
        "DB_PASSWORD": "mypass"
      }
    }
  }
}
```

Alternatively, set the environment variables in your shell before launching the MCP client.

## Architecture

- `DatabaseProvider` — abstract interface with `initialize`, `listTables`, `describeTable`, `runQuery`, `getDatabaseInfo`
- `JdbcProvider` — shared abstract superclass for all JDBC-based providers (connection management, result-set mapping, read-only enforcement)
- `MysqlProvider`, `PostgresProvider`, `MssqlProvider`, `H2Provider`, `OracleProvider`, `SqliteProvider`, `DuckDbProvider` — RDBMS implementations extending `JdbcProvider`
- `CassandraProvider` — non-JDBC implementation using DataStax Java driver directly
- `DbService` — thin delegator that selects the provider based on `DatabaseType`
- `McpHandler` — JSON-RPC handler for the MCP protocol

## Supported tools

- `list_databases` — list all databases on the connected server (catalogs/keyspaces)
- `list_tables` — list all tables (or tables/views in the current database/schema)
- `describe_table` — show column metadata for a table
- `run_query` — execute a read-only SQL/CQL query and return results
- `get_database_info` — return database type, version, and basic metadata
