package org.dorkmaster;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.*;

public class PluginLoader {
    private static final String PLUGINS_DIR = "plugins";

    private static volatile Map<String, DatabaseProvider> providers;
    private static volatile List<String> providerTypes;

    public static DatabaseProvider getProvider(String type) {
        ensureLoaded();
        DatabaseProvider p = providers.get(type);
        if (p == null) {
            throw new IllegalArgumentException("Unsupported database type: " + type
                + ". Supported types: " + String.join(", ", providerTypes));
        }
        return p;
    }

    public static List<String> getSupportedTypes() {
        ensureLoaded();
        return providerTypes;
    }

    private static void ensureLoaded() {
        if (providers != null) return;
        synchronized (PluginLoader.class) {
            if (providers != null) return;
            load();
        }
    }

    private static void load() {
        Map<String, DatabaseProvider> map = new LinkedHashMap<>();

        for (DatabaseProvider p : ServiceLoader.load(DatabaseProvider.class)) {
            register(map, p);
        }

        File pluginsDir = new File(PLUGINS_DIR);
        if (pluginsDir.isDirectory()) {
            File[] jars = pluginsDir.listFiles((dir, name) -> name.endsWith(".jar"));
            if (jars != null && jars.length > 0) {
                URL[] urls = Arrays.stream(jars)
                    .map(f -> { try { return f.toURI().toURL(); } catch (Exception e) { return null; } })
                    .filter(Objects::nonNull)
                    .toArray(URL[]::new);
                if (urls.length > 0) {
                    try (URLClassLoader pluginLoader = new URLClassLoader(urls, PluginLoader.class.getClassLoader())) {
                        for (DatabaseProvider p : ServiceLoader.load(DatabaseProvider.class, pluginLoader)) {
                            register(map, p);
                        }
                    } catch (Exception e) {
                        System.err.println("Warning: error loading plugins: " + e.getMessage());
                    }
                }
            }
        }

        providers = Collections.unmodifiableMap(map);
        providerTypes = List.copyOf(map.keySet());
    }

    private static void register(Map<String, DatabaseProvider> map, DatabaseProvider p) {
        String canonical = p.type();
        if (!map.containsKey(canonical)) {
            map.put(canonical, p);
        }
        for (String alias : p.aliases()) {
            map.putIfAbsent(alias, p);
        }
    }
}
