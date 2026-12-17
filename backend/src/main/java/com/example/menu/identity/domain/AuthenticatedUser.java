
package com.example.menu.identity.domain;

import java.util.Set;
import java.util.UUID;

/** Represents an authenticated user and the effective access permissions. */
public record AuthenticatedUser(
        UUID userId,
        String username,
        String tenant,
        UUID companyId,
        Set<String> modules,
        Set<String> permissions
) {
    public AuthenticatedUser {
        modules = Set.copyOf(modules);
        permissions = Set.copyOf(permissions);
    }

    public boolean hasPermission(String permission) {
        int firstDot = permission.indexOf('.');
        int lastDot = permission.lastIndexOf('.');

        if (firstDot <= 0 || lastDot <= firstDot) {
            return false;
        }

        String module = permission.substring(0, firstDot);
        String readPermission =
                permission.substring(0, lastDot) + ".read";

        return modules.contains(module)
                && permissions.contains(readPermission)
                && permissions.contains(permission);
    }

    public boolean hasModule(String module) {
        return modules.contains(module);
    }

    @Override
    public String toString() {
        return "AuthenticatedUser[hidden]";
    }
}
