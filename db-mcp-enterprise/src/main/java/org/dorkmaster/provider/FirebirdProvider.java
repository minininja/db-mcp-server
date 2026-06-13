package org.dorkmaster.provider;

import java.util.Set;

public class FirebirdProvider extends JdbcProvider {

    @Override
    public String type() { return "firebird"; }

    @Override
    public Set<String> aliases() { return Set.of("firebirdsql"); }

    @Override
    public int defaultPort() { return 3050; }

    @Override
    public String defaultUser() { return "SYSDBA"; }

    @Override
    public String defaultDatabase() { return "test"; }

    @Override
    public String driverClass() { return "org.firebirdsql.jdbc.FBDriver"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:firebirdsql://%s:%d/%s", host, port, database);
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query("""
                SELECT RDB$RELATION_NAME AS name, CAST(COALESCE(RDB$DESCRIPTION, '') AS VARCHAR(200)) AS comment
                FROM RDB$RELATIONS
                WHERE RDB$SYSTEM_FLAG = 0 AND RDB$VIEW_BLR IS NULL
                ORDER BY RDB$RELATION_NAME
                """);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query("""
                SELECT
                    rf.RDB$FIELD_NAME AS name,
                    CASE WHEN f.RDB$FIELD_TYPE IS NOT NULL
                        THEN 'VARCHAR' ELSE 'UNKNOWN'
                    END AS type,
                    CASE WHEN rf.RDB$NULL_FLAG IS NULL THEN 'YES' ELSE 'NO' END AS nullable,
                    COALESCE(rf.RDB$DEFAULT_SOURCE, '') AS default_value,
                    CASE WHEN (SELECT COUNT(*) FROM RDB$INDEX_SEGMENTS iseg
                               JOIN RDB$INDICES i ON iseg.RDB$INDEX_NAME = i.RDB$INDEX_NAME
                               WHERE i.RDB$RELATION_NAME = rf.RDB$RELATION_NAME
                                 AND iseg.RDB$FIELD_NAME = rf.RDB$FIELD_NAME
                                 AND i.RDB$UNIQUE_FLAG = 1) > 0 THEN 'PRI' ELSE ''
                    END AS "key",
                    '' AS extra,
                    CAST(COALESCE(rf.RDB$DESCRIPTION, '') AS VARCHAR(200)) AS comment
                FROM RDB$RELATION_FIELDS rf
                JOIN RDB$FIELDS f ON rf.RDB$FIELD_SOURCE = f.RDB$FIELD_NAME
                WHERE rf.RDB$RELATION_NAME = ?
                ORDER BY rf.RDB$FIELD_POSITION
                """, tableName);
    }

    @Override
    public String versionQuery() { return "SELECT RDB$GET_CONTEXT('SYSTEM', 'ENGINE_VERSION') AS v FROM RDB$DATABASE"; }
}
