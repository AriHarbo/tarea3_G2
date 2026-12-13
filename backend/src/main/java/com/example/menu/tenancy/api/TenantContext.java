package com.example.menu.tenancy.api;

import java.util.Objects;
import java.util.Optional;

/**
 * Thread-bound holder for the resolved tenant of the current HTTP request.
 * Always cleared in a {@code finally} block by the tenancy filter so pooled threads never leak state.
 */
public final class TenantContext {

    public static final String HEADER = "X-Tenant-ID";

    private static final ThreadLocal<TenantDescriptor> CURRENT = new ThreadLocal<>();

    private TenantContext() {}

    public static void set(TenantDescriptor tenant) {
        CURRENT.set(Objects.requireNonNull(tenant, "tenant is required"));
    }

    public static Optional<TenantDescriptor> get() {
        return Optional.ofNullable(CURRENT.get());
    }

    public static TenantDescriptor require() {
        TenantDescriptor tenant = CURRENT.get();
        if (tenant == null) {
            throw new IllegalStateException("No tenant is bound to the current execution context");
        }
        return tenant;
    }

    public static void clear() {
        CURRENT.remove();
    }
}
