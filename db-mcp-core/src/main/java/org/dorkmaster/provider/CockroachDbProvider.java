package org.dorkmaster.provider;

import java.util.Set;

public class CockroachDbProvider extends PostgresProvider {

    @Override
    public String type() { return "cockroachdb"; }

    @Override
    public Set<String> aliases() { return Set.of("cockroach"); }

    @Override
    public int defaultPort() { return 26257; }

    @Override
    public String defaultUser() { return "root"; }

    @Override
    public String defaultDatabase() { return "defaultdb"; }

    @Override
    public String defaultSchema() { return "public"; }
}
