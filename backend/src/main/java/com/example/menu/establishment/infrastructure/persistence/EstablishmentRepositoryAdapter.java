
package com.example.menu.establishment.infrastructure.persistence;

import com.example.menu.establishment.domain.Establishment;
import com.example.menu.establishment.domain.EstablishmentData;
import com.example.menu.establishment.domain.EstablishmentRepository;
import com.example.menu.shared.domain.PageQuery;
import com.example.menu.shared.domain.PageResult;
import com.example.menu.shared.error.ErrorCode;
import com.example.menu.shared.error.MasterException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Implements establishment persistence using JDBC. */
@Repository
public class EstablishmentRepositoryAdapter
        implements EstablishmentRepository {

    private static final String COLUMNS = """
            SELECT id, code, name, address,
                   phone, is_main, is_active
            """;

    private static final String FILTERS = """
            FROM tenant_risoflin.establishments
            WHERE company_id = :companyId
                AND deleted_at IS NULL
                AND (
                    :search = ''
                    OR strpos(lower(code), lower(:search)) > 0
                    OR strpos(lower(name), lower(:search)) > 0
                )
                AND (
                    :status = 'ALL'
                    OR (:status = 'ACTIVE' AND is_active = true)
                    OR (:status = 'INACTIVE' AND is_active = false)
                )
            """;

    private static final String FIND_BY_ID = COLUMNS + """
            FROM tenant_risoflin.establishments
            WHERE company_id = :companyId
                AND id = :id
                AND deleted_at IS NULL
            """;

    private static final RowMapper<Establishment> ROW_MAPPER =
            (rs, rowNum) -> new Establishment(
                    rs.getObject("id", UUID.class),
                    rs.getString("code"),
                    rs.getString("name"),
                    rs.getString("address"),
                    rs.getString("phone"),
                    rs.getBoolean("is_main"),
                    rs.getBoolean("is_active")
            );

    private final NamedParameterJdbcTemplate jdbc;

    public EstablishmentRepositoryAdapter(
            NamedParameterJdbcTemplate jdbc
    ) {
        this.jdbc = jdbc;
    }

    @Override
    public PageResult<Establishment> findAll(
            UUID companyId,
            PageQuery query
    ) {
        String sortColumn = resolveSortColumn(query.sortBy());

        Map<String, Object> parameters = Map.of(
                "companyId", companyId,
                "search", query.search(),
                "status", query.status(),
                "limit", query.size(),
                "offset", query.offset()
        );

        String sql = COLUMNS + FILTERS
                + " ORDER BY " + sortColumn
                + " " + query.direction()
                + ", id ASC"
                + " LIMIT :limit OFFSET :offset";

        List<Establishment> items = jdbc.query(
                sql, parameters, ROW_MAPPER
        );

        Long total = jdbc.queryForObject(
                "SELECT COUNT(*) " + FILTERS,
                parameters,
                Long.class
        );

        return PageResult.of(
                items,
                query,
                total == null ? 0 : total
        );
    }

    @Override
    public Establishment findById(UUID companyId, UUID id) {

        return jdbc.query(
                FIND_BY_ID,
                Map.of("companyId", companyId, "id", id),
                ROW_MAPPER
        ).stream().findFirst().orElseThrow(() ->
                new MasterException(
                        ErrorCode.NOT_FOUND,
                        "Establishment not found"
                )
        );
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Establishment create(
            UUID companyId,
            String username,
            EstablishmentData data
    ) {
        lockCompany(companyId);

        UUID id = UUID.randomUUID();

        validateUniqueCode(companyId, id, data.code());
        validateMain(companyId, id, data.isMain());

        String sql = """
                INSERT INTO tenant_risoflin.establishments (
                    id,
                    company_id,
                    code,
                    name,
                    address,
                    phone,
                    is_main,
                    is_active,
                    created_at,
                    created_by,
                    updated_at,
                    updated_by
                ) VALUES (
                    :id,
                    :companyId,
                    :code,
                    :name,
                    :address,
                    :phone,
                    :isMain,
                    true,
                    now(),
                    :username,
                    now(),
                    :username
                )
                """;

        jdbc.update(
                sql,
                writeParameters(companyId, id, username, data)
        );

        return findById(companyId, id);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Establishment update(
            UUID companyId,
            UUID id,
            String username,
            EstablishmentData data
    ) {
        lockCompany(companyId);

        findById(companyId, id);

        validateUniqueCode(companyId, id, data.code());
        validateMain(companyId, id, data.isMain());

        String sql = """
                UPDATE tenant_risoflin.establishments
                SET code = :code,
                    name = :name,
                    address = :address,
                    phone = :phone,
                    is_main = :isMain,
                    updated_at = now(),
                    updated_by = :username
                WHERE company_id = :companyId
                    AND id = :id
                    AND deleted_at IS NULL
                """;

        requireAffectedRow(jdbc.update(
                sql,
                writeParameters(companyId, id, username, data)
        ));

        return findById(companyId, id);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Establishment changeStatus(
            UUID companyId,
            UUID id,
            String username,
            boolean isActive
    ) {
        lockCompany(companyId);

        String sql = """
                UPDATE tenant_risoflin.establishments
                SET is_active = :isActive,
                    updated_at = now(),
                    updated_by = :username
                WHERE company_id = :companyId
                    AND id = :id
                    AND deleted_at IS NULL
                """;

        requireAffectedRow(jdbc.update(sql, Map.of(
                "companyId", companyId,
                "id", id,
                "username", username,
                "isActive", isActive
        )));

        return findById(companyId, id);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(
            UUID companyId,
            UUID id,
            String username
    ) {
        lockCompany(companyId);

        String sql = """
                UPDATE tenant_risoflin.establishments
                SET deleted_at = now(),
                    deleted_by = :username,
                    updated_at = now(),
                    updated_by = :username
                WHERE company_id = :companyId
                    AND id = :id
                    AND deleted_at IS NULL
                """;

        requireAffectedRow(jdbc.update(sql, Map.of(
                "companyId", companyId,
                "id", id,
                "username", username
        )));
    }

    private void validateUniqueCode(
            UUID companyId,
            UUID id,
            String code
    ) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM tenant_risoflin.establishments
                    WHERE company_id = :companyId
                        AND code = :code
                        AND id <> :id
                        AND deleted_at IS NULL
                )
                """;

        Boolean exists = jdbc.queryForObject(
                sql,
                Map.of(
                        "companyId", companyId,
                        "id", id,
                        "code", code
                ),
                Boolean.class
        );

        if (Boolean.TRUE.equals(exists)) {
            throw new MasterException(
                    ErrorCode.CONFLICT,
                    "Establishment code already exists"
            );
        }
    }

    private void validateMain(
            UUID companyId,
            UUID id,
            boolean isMain
    ) {
        if (!isMain) {
            return;
        }

        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM tenant_risoflin.establishments
                    WHERE company_id = :companyId
                        AND is_main = true
                        AND id <> :id
                        AND deleted_at IS NULL
                )
                """;

        Boolean exists = jdbc.queryForObject(
                sql,
                Map.of("companyId", companyId, "id", id),
                Boolean.class
        );

        if (Boolean.TRUE.equals(exists)) {
            throw new MasterException(
                    ErrorCode.UNPROCESSABLE_ENTITY,
                    "Company already has a main establishment"
            );
        }
    }

    private void lockCompany(UUID companyId) {

        jdbc.queryForList(
                """
                SELECT pg_advisory_xact_lock(
                    hashtextextended(CAST(:companyId AS text), 0)
                )
                """,
                Map.of("companyId", companyId)
        );
    }

    private void requireAffectedRow(int affected) {

        if (affected == 0) {
            throw new MasterException(
                    ErrorCode.NOT_FOUND,
                    "Establishment not found"
            );
        }
    }

    private MapSqlParameterSource writeParameters(
            UUID companyId,
            UUID id,
            String username,
            EstablishmentData data
    ) {
        return new MapSqlParameterSource()
                .addValue("companyId", companyId)
                .addValue("id", id)
                .addValue("username", username)
                .addValue("code", data.code())
                .addValue("name", data.name())
                .addValue("address", data.address())
                .addValue("phone", data.phone(), Types.VARCHAR)
                .addValue("isMain", data.isMain());
    }

    private String resolveSortColumn(String sortBy) {

        if (sortBy == null) {
            return "code";
        }

        return switch (sortBy) {
            case "code" -> "code";
            case "name" -> "name";
            case "isMain" -> "is_main";
            case "isActive" -> "is_active";
            default -> throw new IllegalArgumentException(
                    "Invalid sort column"
            );
        };
    }
}
