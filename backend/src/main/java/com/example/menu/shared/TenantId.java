package com.example.menu.shared;

import java.util.Objects;

/** Tenant code received in the {@code X-Tenant-ID} header, already normalized: lower case letters, digits and '_'. */
public record TenantId(String value) {
    public TenantId {
        Objects.requireNonNull(value, "TenantId cannot be null");
        if (!value.matches("^[a-z0-9_]{3,50}$")) {
            throw new IllegalArgumentException("Invalid tenant identifier format");
        }
    }
}
