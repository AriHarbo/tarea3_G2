
package com.example.menu.emissionpoint.infrastructure.persistence;

import com.example.menu.emissionpoint.domain.EmissionPoint;
import com.example.menu.emissionpoint.domain.EmissionPointData;
import com.example.menu.emissionpoint.domain.EmissionPointRepository;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Implements emission point persistence using JDBC. */
@Repository
public class EmissionPointRepositoryAdapter
        implements EmissionPointRepository {

    private static final String COLUMNS = """
            SELECT id, establishment_id,
                   emission_point_code, name, is_active
            """;

    private static final String FILTERS = """
            FROM tenant_risoflin.emission_points
            WHERE company_id = :companyId
                AND deleted_at IS NULL
                AND (
                    :search = ''
                    OR strpos(
                        lower(emission_point_code),
                        lower(:search)
                    ) > 0
                    OR strpos(lower(name), lower(:search)) > 0
                )
                AND (
                    :status = 'ALL'
                    OR (:status = 'ACTIVE' AND is_active = true)
                    OR (:status = 'INACTIVE' AND is_active = false)
                )
            """;

    private static final String FIND_BY_ID = COLUMNS + """
            FROM tenant_risoflin.emission_points
            WHERE company_id = :companyId
                AND id = :id
                AND deleted_at IS NULL
            """;

    private static final RowMapper<EmissionPoint> ROW_MAPPER =
            (rs, rowNum) -> new EmissionPoint(
                    rs.getObject("id", UUID.class),
                    rs.getObject("establishment_id", UUID.class),
                    rs.getString("emission_point_code"),
                    rs.getString("name"),
                    rs.getBoolean("is_active")
            );

    private final NamedParameterJdbcTemplate jdbc;

    public EmissionPointRepositoryAdapter(
            NamedParameterJdbcTemplate jdbc
    ) {
        this.jdbc = jdbc;
    }

    @Override
    public PageResult<EmissionPoint> findAll(
            UUID companyId,
            UUID establishmentId,
            PageQuery query
    ) {
        String sortColumn = resolveSortColumn(query.sortBy());

        MapSqlParameterSource parameters =
                new MapSqlParameterSource()
                        .addValue("companyId", companyId)
                        .addValue("search", query.search())
                        .addValue("status", query.status())
                        .addValue("limit", query.size())
                        .addValue("offset", query.offset());

        String filters = FILTERS;

        if (establishmentId != null) {
            filters += " AND establishment_id = :establishmentId";
            parameters.addValue(
                    "establishmentId",
                    establishmentId
            );
        }

        String sql = COLUMNS + filters
                + " ORDER BY " + sortColumn
                + " " + query.direction()
                + ", id ASC"
                + " LIMIT :limit OFFSET :offset";

        List<EmissionPoint> items = jdbc.query(
                sql, parameters, ROW_MAPPER
        );

        Long total = jdbc.queryForObject(
                "SELECT COUNT(*) " + filters,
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
    public EmissionPoint findById(UUID companyId, UUID id) {

        return jdbc.query(
                FIND_BY_ID,
                Map.of("companyId", companyId, "id", id),
                ROW_MAPPER
        ).stream().findFirst().orElseThrow(() ->
                new MasterException(
                        ErrorCode.NOT_FOUND,
                        "Emission point not found"
                )
        );
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EmissionPoint create(
            UUID companyId,
            String username,
            EmissionPointData data
    ) {
        lockCompany(companyId);

        UUID id = UUID.randomUUID();

        validateEstablishment(
                companyId, data.establishmentId()
        );

        validateUniqueCode(companyId, id, data);

        String sql = """
                INSERT INTO tenant_risoflin.emission_points (
                    id,
                    company_id,
                    establishment_id,
                    emission_point_code,
                    name,
                    is_active,
                    created_at,
                    created_by,
                    updated_at,
                    updated_by
                ) VALUES (
                    :id,
                    :companyId,
                    :establishmentId,
                    :code,
                    :name,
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
    public EmissionPoint update(
            UUID companyId,
            UUID id,
            String username,
            EmissionPointData data
    ) {
        lockCompany(companyId);

        findById(companyId, id);

        validateEstablishment(
                companyId, data.establishmentId()
        );

        validateUniqueCode(companyId, id, data);

        String sql = """
                UPDATE tenant_risoflin.emission_points
                SET establishment_id = :establishmentId,
                    emission_point_code = :code,
                    name = :name,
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
    public EmissionPoint changeStatus(
            UUID companyId,
            UUID id,
            String username,
            boolean isActive
    ) {
        lockCompany(companyId);

        EmissionPoint current = findById(companyId, id);

        if (isActive) {
            validateEstablishment(
                    companyId,
                    current.establishmentId()
            );
        }

        String sql = """
                UPDATE tenant_risoflin.emission_points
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
                UPDATE tenant_risoflin.emission_points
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

    private void validateEstablishment(
            UUID companyId,
            UUID establishmentId
    ) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM tenant_risoflin.establishments
                    WHERE company_id = :companyId
                        AND id = :establishmentId
                        AND is_active = true
                        AND deleted_at IS NULL
                )
                """;

        Boolean exists = jdbc.queryForObject(
                sql,
                Map.of(
                        "companyId", companyId,
                        "establishmentId", establishmentId
                ),
                Boolean.class
        );

        if (!Boolean.TRUE.equals(exists)) {
            throw new MasterException(
                    ErrorCode.UNPROCESSABLE_ENTITY,
                    "Establishment is not available"
            );
        }
    }

    private void validateUniqueCode(
            UUID companyId,
            UUID id,
            EmissionPointData data
    ) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM tenant_risoflin.emission_points
                    WHERE company_id = :companyId
                        AND establishment_id = :establishmentId
                        AND emission_point_code = :code
                        AND id <> :id
                        AND deleted_at IS NULL
                )
                """;

        Boolean exists = jdbc.queryForObject(
                sql,
                Map.of(
                        "companyId", companyId,
                        "establishmentId", data.establishmentId(),
                        "id", id,
                        "code", data.code()
                ),
                Boolean.class
        );

        if (Boolean.TRUE.equals(exists)) {
            throw new MasterException(
                    ErrorCode.CONFLICT,
                    "Emission point code already exists"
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
                    "Emission point not found"
            );
        }
    }

    private MapSqlParameterSource writeParameters(
            UUID companyId,
            UUID id,
            String username,
            EmissionPointData data
    ) {
        return new MapSqlParameterSource()
                .addValue("companyId", companyId)
                .addValue("id", id)
                .addValue("username", username)
                .addValue("establishmentId", data.establishmentId())
                .addValue("code", data.code())
                .addValue("name", data.name());
    }

    private String resolveSortColumn(String sortBy) {

        if (sortBy == null) {
            return "emission_point_code";
        }

        return switch (sortBy) {
            case "code" -> "emission_point_code";
            case "name" -> "name";
            case "isActive" -> "is_active";
            default -> throw new IllegalArgumentException(
                    "Invalid sort column"
            );
        };
    }
}
