package com.graphql.framework.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reads GraphQL query and mutation files from the classpath.
 * Files are cached after first read for performance.
 *
 * <p>Default lookup paths:</p>
 * <ul>
 *   <li>{@code graphql/queries/} for queries</li>
 *   <li>{@code graphql/mutations/} for mutations</li>
 * </ul>
 *
 * <pre>{@code
 * String query = QueryFileReader.readQuery("getUser.graphql");
 * String mutation = QueryFileReader.readMutation("createUser.graphql");
 * String custom = QueryFileReader.read("custom/path/myQuery.graphql");
 * }</pre>
 */
public final class QueryFileReader {

    private static final Logger log = LoggerFactory.getLogger(QueryFileReader.class);
    private static final String QUERIES_PATH = "graphql/queries/";
    private static final String MUTATIONS_PATH = "graphql/mutations/";

    // Thread-safe cache
    private static final Map<String, String> cache = new ConcurrentHashMap<>();

    private QueryFileReader() {
        // utility class
    }

    /**
     * Reads a query file from the queries directory.
     *
     * @param filename the query file name (e.g., "getUser.graphql")
     * @return the file contents
     */
    public static String readQuery(String filename) {
        return read(QUERIES_PATH + filename);
    }

    /**
     * Reads a mutation file from the mutations directory.
     *
     * @param filename the mutation file name (e.g., "createUser.graphql")
     * @return the file contents
     */
    public static String readMutation(String filename) {
        return read(MUTATIONS_PATH + filename);
    }

    /**
     * Reads a GraphQL file from an arbitrary classpath location.
     *
     * @param resourcePath the full classpath resource path
     * @return the file contents
     * @throws RuntimeException if the file cannot be found or read
     */
    public static String read(String resourcePath) {
        return cache.computeIfAbsent(resourcePath, path -> {
            log.debug("Loading GraphQL file: {}", path);
            try (InputStream input = QueryFileReader.class.getClassLoader().getResourceAsStream(path)) {
                if (input == null) {
                    throw new RuntimeException("GraphQL file not found on classpath: " + path);
                }
                return new String(input.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new RuntimeException("Failed to read GraphQL file: " + path, e);
            }
        });
    }

    /**
     * Clears the file cache. Useful during testing.
     */
    public static void clearCache() {
        cache.clear();
    }
}
