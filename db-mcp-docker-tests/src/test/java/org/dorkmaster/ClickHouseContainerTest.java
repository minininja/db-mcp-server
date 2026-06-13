package org.dorkmaster;

import org.dorkmaster.provider.ClickHouseProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.ClickHouseContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class ClickHouseContainerTest {

    @Container
    static ClickHouseContainer clickhouse = new ClickHouseContainer("clickhouse/clickhouse-server:24.8");

    static ClickHouseProvider provider;

    @BeforeAll
    static void setUp() {
        int port = clickhouse.getMappedPort(8123);
        DatabaseConfig config = new DatabaseConfig(
                "clickhouse", clickhouse.getHost(), port,
                "default", "default", "", "", false
        );
        provider = new ClickHouseProvider();
        provider.initialize(config);
    }

    @Test
    void getDatabaseInfo() throws Exception {
        Map<String, Object> info = provider.getDatabaseInfo();
        assertNotNull(info);
        assertEquals("clickhouse", info.get("type"));
    }

    @Test
    void listTables() throws Exception {
        List<Map<String, Object>> tables = provider.listTables();
        assertNotNull(tables);
    }

    @Test
    void runQuery() throws Exception {
        Map<String, Object> result = provider.runQuery("SELECT 1 AS v", List.of());
        assertNotNull(result);
        assertTrue(result.containsKey("columns"));
    }
}
