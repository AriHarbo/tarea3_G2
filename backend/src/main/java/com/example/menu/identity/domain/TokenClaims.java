
package com.example.menu.identity.domain;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/** Claims extracted from a cryptographically verified access token. */
public record TokenClaims(
        UUID userId,
        String username,
        String tenant,
        UUID companyId,
        String scope,
        String tokenId,
        Instant issuedAt,
        Instant expiresAt,
        Set<String> modules,
        Set<String> permissions
) {
    public TokenClaims {
        modules = Set.copyOf(modules);
        permissions = Set.copyOf(permissions);
    }

    @Override
    public String toString() {
        return "TokenClaims[hidden]";
    }
}
