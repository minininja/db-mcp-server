package org.dorkmaster;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface DatabaseProvider {
    String type();
    default Set<String> aliases() { return Set.of(); }
    int defaultPort();
    String defaultUser();
    String defaultDatabase();
    default String defaultSchema() { return null; }

    void initialize(DatabaseConfig config);

    default boolean supportsIntrospection() { return true; }

    default List<Map<String, Object>> listDatabases() throws SQLException { return List.of(); }
    List<Map<String, Object>> listTables() throws SQLException;
    List<Map<String, Object>> describeTable(String tableName) throws SQLException;
    Map<String, Object> runQuery(String sql, List<Object> params) throws SQLException;
    Map<String, Object> getDatabaseInfo() throws SQLException;
}
