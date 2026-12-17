
package com.example.menu.identity.api;

import java.util.Set;

/** Returns the session information required by the frontend. */
public record SessionResponse(
        String username,
        Set<String> modules,
        Set<String> permissions
) {
}
