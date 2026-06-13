package org.dorkmaster.provider;

import org.dorkmaster.provider.PostgresProvider;
import java.util.Set;

public class RedshiftProvider extends PostgresProvider {

    @Override
    public String type() { return "redshift"; }

    @Override
    public Set<String> aliases() { return Set.of("amazon redshift"); }

    @Override
    public int defaultPort() { return 5439; }

    @Override
    public String defaultUser() { return "awsuser"; }

    @Override
    public String defaultDatabase() { return "dev"; }

    @Override
    public String defaultSchema() { return "public"; }

    @Override
    public String driverClass() { return "org.postgresql.Driver"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:postgresql://%s:%d/%s", host, port, database);
    }
}
