package org.dorkmaster.provider;

import java.sql.*;
import java.util.*;

public class OracleProvider extends JdbcProvider {

    @Override
    public List<Map<String, Object>> listDatabases() throws SQLException {
        List<Map<String, Object>> databases = new ArrayList<>();
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT name FROM v$pdbs ORDER BY name")) {
            while (rs.next()) {
                Map<String, Object> db = new LinkedHashMap<>();
                db.put("name", rs.getString("name"));
                databases.add(db);
            }
        } catch (SQLException e) {
            try (Connection conn = getConnection();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT pdb_name AS name FROM dba_pdbs ORDER BY pdb_name")) {
                while (rs.next()) {
                    Map<String, Object> db = new LinkedHashMap<>();
                    db.put("name", rs.getString("name"));
                    databases.add(db);
                }
            } catch (SQLException e2) {
                throw new SQLException("Error listing databases: " + e2.getMessage(), e2);
            }
        }
        return databases;
    }

    @Override
    public QueryInfo listTablesQuery(String schema) {
        return query("""
                SELECT TABLE_NAME AS name, COALESCE(COMMENTS, '') AS "comment"
                FROM all_tab_comments
                WHERE OWNER = ?
                ORDER BY TABLE_NAME
                """, schema);
    }

    @Override
    public QueryInfo describeTableQuery(String schema, String tableName) {
        return query("""
                SELECT
                    COLUMN_NAME      AS name,
                    DATA_TYPE        AS type,
                    CASE WHEN NULLABLE = 'Y' THEN 'YES' ELSE 'NO' END AS nullable,
                    DATA_DEFAULT     AS default_value,
                    ''               AS "key",
                    ''               AS extra,
                    ''               AS "comment"
                FROM all_tab_columns
                WHERE OWNER = ? AND TABLE_NAME = ?
                ORDER BY COLUMN_ID
                """, schema, tableName);
    }

    @Override
    public String versionQuery() {
        return "SELECT version AS v FROM v$instance";
    }
}
