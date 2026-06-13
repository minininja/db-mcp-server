package org.dorkmaster;

import org.dorkmaster.provider.ElasticsearchProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.elasticsearch.ElasticsearchContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class ElasticsearchContainerTest {

    @Container
    static ElasticsearchContainer es = new ElasticsearchContainer(
            DockerImageName.parse("docker.elastic.co/elasticsearch/elasticsearch:8.15.0")
    ).withEnv("xpack.security.enabled", "false")
     .withEnv("discovery.type", "single-node");

    static ElasticsearchProvider provider;

    @BeforeAll
    static void setUp() {
        int port = es.getMappedPort(9200);
        DatabaseConfig config = new DatabaseConfig("elasticsearch", es.getHost(), port, "", "", "", "", false);
        provider = new ElasticsearchProvider();
        provider.initialize(config);
    }

    @Test
    void getDatabaseInfo() throws Exception {
        Map<String, Object> info = provider.getDatabaseInfo();
        assertNotNull(info);
        assertEquals("elasticsearch", info.get("type"));
        assertNotNull(info.get("version"));
    }

    @Test
    void listTables() throws Exception {
        List<Map<String, Object>> tables = provider.listTables();
        assertNotNull(tables);
    }

    @Test
    void runQuery() throws Exception {
        Map<String, Object> result = provider.runQuery("SELECT 1", List.of());
        assertNotNull(result);
        assertTrue(result.containsKey("columns"));
    }
}
