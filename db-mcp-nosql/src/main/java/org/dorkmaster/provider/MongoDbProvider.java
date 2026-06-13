package org.dorkmaster.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.dorkmaster.DatabaseConfig;
import org.dorkmaster.DatabaseProvider;

import java.sql.SQLException;
import java.util.*;

import static com.mongodb.client.model.Filters.*;

public class MongoDbProvider implements DatabaseProvider {

    private final ObjectMapper json = new ObjectMapper();
    private DatabaseConfig config;
    private MongoClient mongoClient;

    @Override
    public String type() { return "mongodb"; }

    @Override
    public Set<String> aliases() { return Set.of("mongo"); }

    @Override
    public int defaultPort() { return 27017; }

    @Override
    public String defaultUser() { return ""; }

    @Override
    public String defaultDatabase() { return ""; }

    @Override
    public void initialize(DatabaseConfig config) {
        this.config = config;
    }

    private MongoClient client() {
        if (mongoClient == null) {
            String uri = config.user() != null && !config.user().isBlank()
                    ? String.format("mongodb://%s:%s@%s:%d", config.user(), config.password(), config.host(), config.port())
                    : String.format("mongodb://%s:%d", config.host(), config.port());
            mongoClient = MongoClients.create(uri);
        }
        return mongoClient;
    }

    private MongoDatabase db() {
        return client().getDatabase(config.database());
    }

    @Override
    public List<Map<String, Object>> listDatabases() throws SQLException {
        try {
            List<Map<String, Object>> dbs = new ArrayList<>();
            for (String name : client().listDatabaseNames()) {
                Map<String, Object> db = new LinkedHashMap<>();
                db.put("name", name);
                dbs.add(db);
            }
            return dbs;
        } catch (Exception e) {
            throw new SQLException("Error listing databases: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Map<String, Object>> listTables() throws SQLException {
        try {
            List<Map<String, Object>> collections = new ArrayList<>();
            for (String name : db().listCollectionNames()) {
                Map<String, Object> col = new LinkedHashMap<>();
                col.put("name", name);
                col.put("comment", "");
                collections.add(col);
            }
            return collections;
        } catch (Exception e) {
            throw new SQLException("Error listing collections: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Map<String, Object>> describeTable(String tableName) throws SQLException {
        try {
            Document sample = db().getCollection(tableName).find().first();
            List<Map<String, Object>> fields = new ArrayList<>();
            if (sample != null) {
                for (String key : sample.keySet()) {
                    Map<String, Object> field = new LinkedHashMap<>();
                    field.put("name", key);
                    Object val = sample.get(key);
                    field.put("type", val != null ? val.getClass().getSimpleName() : "unknown");
                    field.put("nullable", "YES");
                    field.put("default", "");
                    field.put("key", key.equals("_id") ? "PRI" : "");
                    field.put("extra", "");
                    field.put("comment", "");
                    fields.add(field);
                }
            }
            return fields;
        } catch (Exception e) {
            throw new SQLException("Error describing collection: " + e.getMessage(), e);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> runQuery(String sql, List<Object> params) throws SQLException {
        try {
            Document queryDoc = Document.parse(sql);
            String collectionName = queryDoc.getString("collection");
            if (collectionName == null) {
                throw new SQLException("MongoDB query must include a 'collection' field. Example: {\"collection\": \"users\", \"filter\": {\"name\": \"Alice\"}}");
            }

            Document filter = (Document) queryDoc.get("filter");
            Document projection = (Document) queryDoc.get("projection");
            Document sort = (Document) queryDoc.get("sort");
            Integer limit = queryDoc.getInteger("limit");

            var find = db().getCollection(collectionName).find(filter != null ? filter : new Document());
            if (projection != null) find.projection(projection);
            if (sort != null) find.sort(sort);
            if (limit != null) find.limit(limit);

            long start = System.nanoTime();
            List<Map<String, Object>> rows = new ArrayList<>();
            for (Document doc : find) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (String key : doc.keySet()) {
                    Object val = doc.get(key);
                    if (val instanceof List || val instanceof Map) {
                        row.put(key, val.toString());
                    } else {
                        row.put(key, val);
                    }
                }
                rows.add(row);
            }
            long duration = System.nanoTime() - start;

            List<String> columns = rows.isEmpty() ? List.of() : new ArrayList<>(rows.getFirst().keySet());

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("columns", columns);
            result.put("rows", rows);
            result.put("rowCount", rows.size());
            result.put("durationMs", duration / 1_000_000.0);
            return result;
        } catch (SQLException e) {
            throw e;
        } catch (Exception e) {
            throw new SQLException("Query error: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> getDatabaseInfo() throws SQLException {
        try {
            Document buildInfo = client().getDatabase("admin").runCommand(new Document("buildInfo", 1));
            Map<String, Object> info = new LinkedHashMap<>();
            info.put("type", "mongodb");
            info.put("host", config.host() + ":" + config.port());
            info.put("port", config.port());
            info.put("database", config.database());
            info.put("user", config.user() != null ? config.user() : "");
            info.put("version", buildInfo.get("version"));
            return info;
        } catch (Exception e) {
            throw new SQLException("Error getting database info: " + e.getMessage(), e);
        }
    }
}
