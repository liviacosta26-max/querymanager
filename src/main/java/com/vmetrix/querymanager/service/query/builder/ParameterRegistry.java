package com.vmetrix.querymanager.service.query.builder;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Generates unique sequential named parameter keys (:p1, :p2, ...) for a single query build.
 * A new instance must be created per request — it is NOT thread-safe across requests.
 */
public final class ParameterRegistry {

    private final AtomicInteger counter = new AtomicInteger(0);

    public String next() {
        return "p" + counter.incrementAndGet();
    }

    public int count() {
        return counter.get();
    }
}
