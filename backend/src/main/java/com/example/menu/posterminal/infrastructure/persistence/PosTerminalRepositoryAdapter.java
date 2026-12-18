
package com.example.menu.posterminal.infrastructure.persistence;

import com.example.menu.posterminal.domain.PosTerminal;
import com.example.menu.posterminal.domain.PosTerminalData;
import com.example.menu.posterminal.domain.PosTerminalRepository;
import com.example.menu.posterminal.domain.PosTerminalStatus;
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

/**
 - POS terminal persistence over JDBC.
 Every query is scoped by company_id and skips soft-deleted rows.
 */
@Repository
public class PosTerminalRepositoryAdapter
        implements PosTerminalRepository {

    private static final String COLUMNS = """
            SELECT id, emission_point_id, code, name, status
            """;

    private static final String FILTERS = """
            FROM tenant_risoflin.pos_terminals
            WHERE company_id = :companyId
                AND deleted_at IS NULL
                AND (
                    :search = ''
                    OR strpos(lower(code), lower(:search)) > 0
                    OR strpos(lower(name), lower(:search)) > 0
                )
                AND (
                    :status = 'ALL'
                    OR (:status = 'ACTIVE' AND status = 'ACTIVE')
                    OR (:status = 'INACTIVE' AND status = 'INACTIVE')
                )
            """;

    private static final String FIND_BY_ID = COLUMNS + """
            FROM tenant_risoflin.pos_terminals
            WHERE company_id = :companyId
                AND id = :id
                AND deleted_at IS NULL
            """;

    private static final RowMapper<PosTerminal> ROW_MAPPER =
            (rs, rowNum) -> new PosTerminal(
                    rs.getObject("id", UUID.class),
                    rs.getObject(
                            "emission_point_id", UUID.class
                    ),
                    rs.getString("code"),
                    rs.getString("name"),
                    PosTerminalStatus.from(rs.getString("status"))
            );

    private final NamedParameterJdbcTemplate jdbc;

    public PosTerminalRepositoryAdapter(
            NamedParameterJdbcTemplate jdbc
    ) {
        this.jdbc = jdbc;
    }

    @Override
    public PageResult<PosTerminal> findAll(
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

        List<PosTerminal> items = jdbc.query(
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
    public PosTerminal findById(UUID companyId, UUID id) {

        return jdbc.query(
                FIND_BY_ID,
                Map.of("companyId", companyId, "id", id),
                ROW_MAPPER
        ).stream().findFirst().orElseThrow(() ->
                new MasterException(
                        ErrorCode.NOT_FOUND,
                        "POS terminal not found"
                )
        );
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PosTerminal create(
            UUID companyId,
            String username,
            PosTerminalData data
    ) {
        lockCompany(companyId);

        UUID id = UUID.randomUUID();

        validateEmissionPoint(
                companyId, data.emissionPointId()
        );

        validateUniqueCode(companyId, id, data.code());

        String sql = """
                INSERT INTO tenant_risoflin.pos_terminals (
                    id,
                    company_id,
                    emission_point_id,
                    code,
                    name,
                    status,
                    created_at,
                    created_by,
                    updated_at,
                    updated_by
                ) VALUES (
                    :id,
                    :companyId,
                    :emissionPointId,
                    :code,
                    :name,
                    :status,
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
    public PosTerminal update(
            UUID companyId,
            UUID id,
            String username,
            PosTerminalData data
    ) {
        lockCompany(companyId);

        findById(companyId, id);

        validateEmissionPoint(
                companyId, data.emissionPointId()
        );

        validateUniqueCode(companyId, id, data.code());

        String sql = """
                UPDATE tenant_risoflin.pos_terminals
                SET emission_point_id = :emissionPointId,
                    code = :code,
                    name = :name,
                    status = :status,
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
    public PosTerminal changeStatus(
            UUID companyId,
            UUID id,
            String username,
            boolean isActive
    ) {
        lockCompany(companyId);

        PosTerminal current = findById(companyId, id);

        if (isActive) {
            validateEmissionPoint(
                    companyId, current.emissionPointId()
            );
        }

        String sql = """
                UPDATE tenant_risoflin.pos_terminals
                SET status = :status,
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
                "status", isActive ? "ACTIVE" : "INACTIVE"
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

        // Logical delete: the row is kept, only the deletion audit columns are set.
        String sql = """
                UPDATE tenant_risoflin.pos_terminals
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

    private void validateEmissionPoint(
            UUID companyId,
            UUID emissionPointId
    ) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM tenant_risoflin.emission_points
                    WHERE company_id = :companyId
                        AND id = :emissionPointId
                        AND is_active = true
                        AND deleted_at IS NULL
                )
                """;

        Boolean exists = jdbc.queryForObject(
                sql,
                Map.of(
                        "companyId", companyId,
                        "emissionPointId", emissionPointId
                ),
                Boolean.class
        );

        if (!Boolean.TRUE.equals(exists)) {
            throw new MasterException(
                    ErrorCode.UNPROCESSABLE_ENTITY,
                    "Emission point is not available"
            );
        }
    }

    private void validateUniqueCode(
            UUID companyId,
            UUID id,
            String code
    ) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM tenant_risoflin.pos_terminals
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
                    "POS terminal code already exists"
            );
        }
    }

    private void lockCompany(UUID companyId) {

        // Serializes writes for the same company so the uniqueness checks cannot race.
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
                    "POS terminal not found"
            );
        }
    }

    private MapSqlParameterSource writeParameters(
            UUID companyId,
            UUID id,
            String username,
            PosTerminalData data
    ) {
        return new MapSqlParameterSource()
                .addValue("companyId", companyId)
                .addValue("id", id)
                .addValue("username", username)
                .addValue(
                        "emissionPointId",
                        data.emissionPointId()
                )
                .addValue("code", data.code())
                .addValue("name", data.name())
                .addValue(
                        "status",
                        data.status().name()
                );
    }

    private String resolveSortColumn(String sortBy) {

        if (sortBy == null) {
            return "code";
        }

        // Only known columns are accepted, so the ORDER BY stays injection-safe.
        return switch (sortBy) {
            case "code" -> "code";
            case "name" -> "name";
            case "status" -> "status";
            default -> throw new IllegalArgumentException(
                    "Invalid sort column"
            );
        };
    }
}
