package org.dorkmaster.provider;

import java.util.Set;

public class MariaDBProvider extends MysqlProvider {

    @Override
    public String type() { return "mariadb"; }

    @Override
    public String driverClass() { return "org.mariadb.jdbc.Driver"; }

    @Override
    public String jdbcUrl(String host, int port, String database, String schema) {
        return String.format("jdbc:mariadb://%s:%d/%s", host, port, database);
    }
}
