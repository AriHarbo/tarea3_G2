package com.example.menu.tenancy.api;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/** Public immutable snapshot of a resolved tenant for the current request. */
public record TenantDescriptor(
        UUID id,
        String code,
        String name,
        String schemaName,
        String status) {

    public static final Pattern SCHEMA_NAME_PATTERN = Pattern.compile("^[a-z][a-z0-9_]{0,62}$");

    public TenantDescriptor {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(code, "code is required");
        Objects.requireNonNull(name, "name is required");
        Objects.requireNonNull(schemaName, "schemaName is required");
        Objects.requireNonNull(status, "status is required");
        if (!SCHEMA_NAME_PATTERN.matcher(schemaName).matches()) {
            throw new IllegalArgumentException("Invalid tenant schema name");
        }
    }
}
