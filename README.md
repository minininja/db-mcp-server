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

Set the `DB_*` environment variables in your MCP client configuration. Examples for each supported type:

### MySQL / MariaDB

```json
{
  "mcpServers": {
    "database": {
      "command": "java",
      "args": ["-jar", "/path/to/db-mcp-server-1.0.0.jar"],
      "env": {
        "DB_TYPE": "mysql",
        "DB_HOST": "localhost",
        "DB_PORT": "3306",
        "DB_NAME": "titanic",
        "DB_USER": "darcy",
        "DB_PASSWORD": "elizabeth"
      }
    }
  }
}
```

### PostgreSQL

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
        "DB_NAME": "mayflower",
        "DB_USER": "gatsby",
        "DB_PASSWORD": "daisy"
      }
    }
  }
}
```

### MSSQL

```json
{
  "mcpServers": {
    "database": {
      "command": "java",
      "args": ["-jar", "/path/to/db-mcp-server-1.0.0.jar"],
      "env": {
        "DB_TYPE": "mssql",
        "DB_HOST": "localhost",
        "DB_PORT": "1433",
        "DB_NAME": "endeavour",
        "DB_USER": "rhett",
        "DB_PASSWORD": "scarlett"
      }
    }
  }
}
```

### H2

```json
{
  "mcpServers": {
    "database": {
      "command": "java",
      "args": ["-jar", "/path/to/db-mcp-server-1.0.0.jar"],
      "env": {
        "DB_TYPE": "h2",
        "DB_HOST": "localhost",
        "DB_PORT": "9092",
        "DB_NAME": "beagle",
        "DB_USER": "heathcliff",
        "DB_PASSWORD": "catherine"
      }
    }
  }
}
```

### Oracle

```json
{
  "mcpServers": {
    "database": {
      "command": "java",
      "args": ["-jar", "/path/to/db-mcp-server-1.0.0.jar"],
      "env": {
        "DB_TYPE": "oracle",
        "DB_HOST": "localhost",
        "DB_PORT": "1521",
        "DB_NAME": "XE",
        "DB_USER": "odysseus",
        "DB_PASSWORD": "penelope"
      }
    }
  }
}
```

### Cassandra

```json
{
  "mcpServers": {
    "database": {
      "command": "java",
      "args": ["-jar", "/path/to/db-mcp-server-1.0.0.jar"],
      "env": {
        "DB_TYPE": "cassandra",
        "DB_HOST": "localhost",
        "DB_PORT": "9042",
        "DB_NAME": "",
        "DB_USER": "tarzan",
        "DB_PASSWORD": "jane"
      }
    }
  }
}
```

### SQLite

```json
{
  "mcpServers": {
    "database": {
      "command": "java",
      "args": ["-jar", "/path/to/db-mcp-server-1.0.0.jar"],
      "env": {
        "DB_TYPE": "sqlite",
        "DB_NAME": "/path/to/quark.db"
      }
    }
  }
}
```

### DuckDB

```json
{
  "mcpServers": {
    "database": {
      "command": "java",
      "args": ["-jar", "/path/to/db-mcp-server-1.0.0.jar"],
      "env": {
        "DB_TYPE": "duckdb",
        "DB_NAME": "/path/to/fjord.db"
      }
    }
  }
}
```

For file-based types (SQLite, DuckDB), omit `DB_HOST`, `DB_PORT`, `DB_USER`, and `DB_PASSWORD`. Set `DB_NAME` to `:memory:` for an in-memory database.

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
