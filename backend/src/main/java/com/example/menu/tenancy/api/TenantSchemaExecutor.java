package com.example.menu.tenancy.api;

import java.util.function.Supplier;

/**
 * Executes database operations within the PostgreSQL schema of the resolved tenant.
 * Implementations must run inside a transaction using {@code SET LOCAL search_path}
 * so the connection pool never retains tenant state across requests.
 */
public interface TenantSchemaExecutor {

    <T> T executeReadOnly(Supplier<T> action);

    <T> T executeWrite(Supplier<T> action);

    default void runWrite(Runnable action) {
        executeWrite(() -> {
            action.run();
            return null;
        });
    }
}
