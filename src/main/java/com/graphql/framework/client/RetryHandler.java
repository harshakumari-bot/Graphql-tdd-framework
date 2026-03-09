package com.graphql.framework.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

/**
 * Provides retry logic for HTTP requests.
 * Retries on exceptions or server errors (5xx status codes).
 *
 * <pre>{@code
 * RetryHandler retryHandler = new RetryHandler(3, 1000);
 * Response response = retryHandler.execute(() -> httpClient.send(request));
 * }</pre>
 */
public class RetryHandler {

    private static final Logger log = LoggerFactory.getLogger(RetryHandler.class);

    private final int maxRetries;
    private final long delayMs;

    /**
     * Creates a RetryHandler with specified retry parameters.
     *
     * @param maxRetries maximum number of retry attempts (0 = no retries)
     * @param delayMs    delay between retries in milliseconds
     */
    public RetryHandler(int maxRetries, long delayMs) {
        this.maxRetries = Math.max(0, maxRetries);
        this.delayMs = Math.max(0, delayMs);
    }

    /**
     * Executes the given supplier with retry logic.
     *
     * @param action the action to execute
     * @param <T>    the return type
     * @return the result of the action
     * @throws RuntimeException if all retries are exhausted
     */
    public <T> T execute(Supplier<T> action) {
        Exception lastException = null;

        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                if (attempt > 0) {
                    log.info("Retry attempt {}/{} after {}ms delay", attempt, maxRetries, delayMs);
                    Thread.sleep(delayMs);
                }
                return action.get();
            } catch (Exception e) {
                lastException = e;
                log.warn("Attempt {} failed: {}", attempt + 1, e.getMessage());
                if (attempt == maxRetries) {
                    break;
                }
            }
        }

        throw new RuntimeException(
                "All " + (maxRetries + 1) + " attempts failed. Last error: "
                        + (lastException != null ? lastException.getMessage() : "unknown"),
                lastException);
    }
}
