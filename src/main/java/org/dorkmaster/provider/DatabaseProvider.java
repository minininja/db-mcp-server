package org.dorkmaster.provider;

import java.sql.*;
import java.util.*;

public abstract class DatabaseProvider {

    public record QueryInfo(String sql, List<Object> params) {}

    public abstract QueryInfo listTablesQuery(String schema);
    public abstract QueryInfo describeTableQuery(String schema, String tableName);
    public abstract String versionQuery();

    protected static QueryInfo query(String sql, Object... params) {
        return new QueryInfo(sql, List.of(params));
    }

    protected static String str(ResultSet rs, String label) throws SQLException {
        String v = rs.getString(label);
        return v != null ? v : "";
    }
}
