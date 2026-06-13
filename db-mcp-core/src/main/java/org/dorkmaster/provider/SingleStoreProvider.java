package org.dorkmaster.provider;

import java.util.Set;

public class SingleStoreProvider extends MysqlProvider {

    @Override
    public String type() { return "singlestore"; }

    @Override
    public Set<String> aliases() { return Set.of("single store"); }

    @Override
    public String defaultDatabase() { return "singlestore"; }
}
