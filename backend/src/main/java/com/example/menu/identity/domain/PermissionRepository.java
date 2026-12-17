
package com.example.menu.identity.domain;

import java.util.Set;

/** Port for verifying user access and permissions. */
public interface PermissionRepository {

    boolean hasCompanyAccess(TokenClaims claims);

    Set<String> findPermissions(TokenClaims claims);

    Set<String> findModules(TokenClaims claims);
}
