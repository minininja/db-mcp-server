package org.dorkmaster.provider;

import org.dorkmaster.provider.JdbcProvider;
import java.util.Set;

public class VerticaProvider extends JdbcProvider {

    @Override
    public String type() { return "vertica"; }

    @Override
    public Set<String> aliases() { return Set.of(); }

    @Override
    public int defaultPort() { return 5433; }

    @Override
    public String defaultUser() { return "dbadmin"; }

    @Override
    public String defaultDatabase() { return "vmart"; }

    @Override
    public String defaultSchema() { return "public"; }

    @Override
    public String driverClass() { return "com.vertica.jdbc.Driver"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:vertica://%s:%d/%s", host, port, database);
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query(
            "SELECT table_name AS name, '' AS comment\n" +
            "FROM information_schema.tables\n" +
            "WHERE table_schema = ? AND table_type = 'TABLE'\n" +
            "ORDER BY table_name",
            schema
        );
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query(
            "SELECT\n" +
            "    column_name AS name,\n" +
            "    data_type AS type,\n" +
            "    is_nullable AS nullable,\n" +
            "    column_default AS default_value,\n" +
            "    '' AS \"key\",\n" +
            "    '' AS extra,\n" +
            "    '' AS comment\n" +
            "FROM information_schema.columns\n" +
            "WHERE table_schema = ? AND table_name = ?\n" +
            "ORDER BY ordinal_position",
            schema, tableName
        );
    }

    @Override
    public String versionQuery() { return "SELECT VERSION() AS v"; }
}
