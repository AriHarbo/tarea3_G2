
package com.example.menu.identity.application;

import com.example.menu.identity.domain.AuthenticatedUser;
import com.example.menu.identity.domain.PermissionRepository;
import com.example.menu.identity.domain.TokenClaims;
import com.example.menu.identity.domain.TokenValidationException;
import com.example.menu.shared.error.ErrorCode;

import java.util.HashSet;
import java.util.Set;

/** Resolves the effective access of a verified token. */
public final class AuthorizeTokenUseCase {

    private final PermissionRepository permissions;

    public AuthorizeTokenUseCase(PermissionRepository permissions) {
        this.permissions = permissions;
    }

    public AuthenticatedUser execute(TokenClaims claims) {

        if (!permissions.hasCompanyAccess(claims)) {
            throw new TokenValidationException(
                    ErrorCode.FORBIDDEN,
                    "Company access denied"
            );
        }

        Set<String> effectiveModules =
                new HashSet<>(claims.modules());

        effectiveModules.retainAll(
                permissions.findModules(claims)
        );

        Set<String> effectivePermissions =
                new HashSet<>(claims.permissions());

        effectivePermissions.retainAll(
                permissions.findPermissions(claims)
        );

        effectivePermissions.removeIf(permission ->
                !belongsToModule(permission, effectiveModules));

        return new AuthenticatedUser(
                claims.userId(),
                claims.username(),
                claims.tenant(),
                claims.companyId(),
                effectiveModules,
                effectivePermissions
        );
    }

    private boolean belongsToModule(
            String permission,
            Set<String> modules
    ) {
        int separator = permission.indexOf('.');

        return separator > 0
                && modules.contains(
                permission.substring(0, separator));
    }
}
