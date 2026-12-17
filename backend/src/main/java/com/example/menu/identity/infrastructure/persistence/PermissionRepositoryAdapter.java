
package com.example.menu.identity.infrastructure.persistence;

import com.example.menu.identity.domain.PermissionRepository;
import com.example.menu.identity.domain.TokenClaims;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import java.util.UUID;


/** Reads the permissions assigned to a user within a company. */
@Repository
public class PermissionRepositoryAdapter implements PermissionRepository {


    private static final String ASSIGNED_ROLES = """
        WITH assigned_roles AS (
            SELECT DISTINCT r.id, r.grants_all_permissions
            FROM tenant_risoflin.user_accounts u
            JOIN tenant_risoflin.user_security_roles ur
                ON ur.user_id = u.id
            JOIN tenant_risoflin.security_roles r
                ON r.id = ur.role_id
            JOIN tenant_risoflin.companies c
                ON c.id = :companyId
            WHERE u.id = :userId
                AND u.username = :username
                AND (
                    ur.company_id = c.id
                    OR (
                        ur.company_id IS NULL
                        AND :isAllowedTestUser = true
                    )
                )
                AND u.status = 'ACTIVE'
                AND c.status = 'ACTIVE'
                AND u.deleted_at IS NULL
                AND ur.deleted_at IS NULL
                AND r.deleted_at IS NULL
                AND c.deleted_at IS NULL
        )
        """;

    private static final String CHECK_ACCESS_QUERY = ASSIGNED_ROLES + """
            SELECT EXISTS (
                SELECT 1 FROM assigned_roles
            )
            """;


    private static final String PERMISSION_SCOPE = """
        FROM public.security_permissions p
        WHERE p.is_active = true
            AND p.deleted_at IS NULL
            AND EXISTS (
                SELECT 1
                FROM assigned_roles ar
                WHERE ar.grants_all_permissions = true
                    OR EXISTS (
                        SELECT 1
                        FROM tenant_risoflin.security_role_permissions rp
                        WHERE rp.role_id = ar.id
                            AND rp.permission_id = p.id
                            AND rp.deleted_at IS NULL
                    )
            )
        """;

    private static final String FIND_PERMISSIONS_QUERY =
            ASSIGNED_ROLES + "SELECT DISTINCT p.code\n" + PERMISSION_SCOPE;

    private static final String FIND_MODULES_QUERY =
            ASSIGNED_ROLES + "SELECT DISTINCT lower(p.module)\n" + PERMISSION_SCOPE;



    private final NamedParameterJdbcTemplate jdbc;
    private final UUID testCompanyId;
    private final Set<UUID> testUserIds;

    public PermissionRepositoryAdapter(
            NamedParameterJdbcTemplate jdbc,
            @Value("${TEST_COMPANY_ID}") UUID testCompanyId,
            @Value("${TEST_ADMIN_ID}") UUID adminId,
            @Value("${TEST_EDITOR_ID}") UUID editorId,
            @Value("${TEST_READER_ID}") UUID readerId
    ) {
        this.jdbc = jdbc;
        this.testCompanyId = testCompanyId;
        this.testUserIds = Set.of(adminId, editorId, readerId);
    }


    @Override
    public boolean hasCompanyAccess(TokenClaims claims) {

        Boolean result = jdbc.queryForObject(
                CHECK_ACCESS_QUERY,
                parameters(claims),
                Boolean.class
        );

        return Boolean.TRUE.equals(result);
    }

    @Override
    public Set<String> findPermissions(TokenClaims claims) {

        return Set.copyOf(jdbc.queryForList(
                FIND_PERMISSIONS_QUERY,
                parameters(claims),
                String.class
        ));
    }


    private Map<String, Object> parameters(TokenClaims claims) {

        boolean isAllowedTestUser =
                testCompanyId.equals(claims.companyId())
                        && testUserIds.contains(claims.userId());

        return Map.of(
                "userId", claims.userId(),
                "username", claims.username(),
                "companyId", claims.companyId(),
                "isAllowedTestUser", isAllowedTestUser
        );
    }


    @Override
    public Set<String> findModules(TokenClaims claims) {

        return Set.copyOf(jdbc.queryForList(
                FIND_MODULES_QUERY,
                parameters(claims),
                String.class
        ));
    }


}
