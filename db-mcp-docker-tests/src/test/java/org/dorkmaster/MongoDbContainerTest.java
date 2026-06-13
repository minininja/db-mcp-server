package org.dorkmaster;

import org.dorkmaster.provider.MongoDbProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class MongoDbContainerTest {

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7.0").withExposedPorts(27017);

    static MongoDbProvider provider;

    @BeforeAll
    static void setUp() {
        int port = mongo.getMappedPort(27017);
        DatabaseConfig config = new DatabaseConfig("mongodb", mongo.getHost(), port, "test", "", "", "", false);
        provider = new MongoDbProvider();
        provider.initialize(config);
    }

    @Test
    void listTables() throws Exception {
        List<Map<String, Object>> tables = provider.listTables();
        assertNotNull(tables);
    }

    @Test
    void getDatabaseInfo() throws Exception {
        Map<String, Object> info = provider.getDatabaseInfo();
        assertNotNull(info);
        assertEquals("mongodb", info.get("type"));
    }

    @Test
    void runQuery() throws Exception {
        Map<String, Object> result = provider.runQuery("{\"collection\": \"test\", \"filter\": {\"name\": \"hello\"}}", List.of());
        assertNotNull(result);
        assertTrue(result.containsKey("columns"));
    }

    @Test
    void listDatabases() throws Exception {
        List<Map<String, Object>> dbs = provider.listDatabases();
        assertNotNull(dbs);
    }
}
