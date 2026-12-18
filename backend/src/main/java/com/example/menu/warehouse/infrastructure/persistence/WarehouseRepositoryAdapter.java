
package com.example.menu.warehouse.infrastructure.persistence;

import com.example.menu.shared.domain.PageQuery;
import com.example.menu.shared.domain.PageResult;
import com.example.menu.shared.error.ErrorCode;
import com.example.menu.shared.error.MasterException;
import com.example.menu.warehouse.domain.Warehouse;
import com.example.menu.warehouse.domain.WarehouseData;
import com.example.menu.warehouse.domain.WarehouseRepository;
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

/**
 - Warehouse persistence over JDBC.
 Every query is scoped by company_id and skips soft-deleted rows.
 */
@Repository
public class WarehouseRepositoryAdapter
        implements WarehouseRepository {

    private static final String COLUMNS = """
            SELECT id, establishment_id, code, name,
                   address, default_cost_center_id,
                   profit_center_id, is_main, is_active
            """;

    private static final String FILTERS = """
            FROM tenant_risoflin.warehouses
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
            FROM tenant_risoflin.warehouses
            WHERE company_id = :companyId
                AND id = :id
                AND deleted_at IS NULL
            """;

    private static final RowMapper<Warehouse> ROW_MAPPER =
            (rs, rowNum) -> new Warehouse(
                    rs.getObject("id", UUID.class),
                    rs.getObject(
                            "establishment_id", UUID.class
                    ),
                    rs.getString("code"),
                    rs.getString("name"),
                    rs.getString("address"),
                    rs.getObject(
                            "default_cost_center_id", Long.class
                    ),
                    rs.getObject(
                            "profit_center_id", Long.class
                    ),
                    rs.getBoolean("is_main"),
                    rs.getBoolean("is_active")
            );

    private final NamedParameterJdbcTemplate jdbc;

    public WarehouseRepositoryAdapter(
            NamedParameterJdbcTemplate jdbc
    ) {
        this.jdbc = jdbc;
    }

    @Override
    public PageResult<Warehouse> findAll(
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

        List<Warehouse> items = jdbc.query(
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
    public Warehouse findById(UUID companyId, UUID id) {

        return jdbc.query(
                FIND_BY_ID,
                Map.of("companyId", companyId, "id", id),
                ROW_MAPPER
        ).stream().findFirst().orElseThrow(() ->
                new MasterException(
                        ErrorCode.NOT_FOUND,
                        "Warehouse not found"
                )
        );
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Warehouse create(
            UUID companyId,
            String username,
            WarehouseData data
    ) {
        lockCompany(companyId);

        UUID id = UUID.randomUUID();

        validateReferences(companyId, id, data);

        String sql = """
                INSERT INTO tenant_risoflin.warehouses (
                    id,
                    company_id,
                    establishment_id,
                    code,
                    name,
                    address,
                    default_cost_center_id,
                    profit_center_id,
                    is_main,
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
                    :address,
                    :defaultCostCenterId,
                    :profitCenterId,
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
    public Warehouse update(
            UUID companyId,
            UUID id,
            String username,
            WarehouseData data
    ) {
        lockCompany(companyId);

        findById(companyId, id);

        validateReferences(companyId, id, data);

        String sql = """
                UPDATE tenant_risoflin.warehouses
                SET establishment_id = :establishmentId,
                    code = :code,
                    name = :name,
                    address = :address,
                    default_cost_center_id = :defaultCostCenterId,
                    profit_center_id = :profitCenterId,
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
    public Warehouse changeStatus(
            UUID companyId,
            UUID id,
            String username,
            boolean isActive
    ) {
        lockCompany(companyId);

        if (isActive) {
            Warehouse current = findById(companyId, id);

            validateReferences(
                    companyId,
                    id,
                    new WarehouseData(
                            current.establishmentId(),
                            current.code(),
                            current.name(),
                            current.address(),
                            current.defaultCostCenterId(),
                            current.profitCenterId(),
                            current.isMain()
                    )
            );
        }

        String sql = """
                UPDATE tenant_risoflin.warehouses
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

        // Logical delete: the row is kept, only the deletion audit columns are set.
        String sql = """
                UPDATE tenant_risoflin.warehouses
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

    private void validateReferences(
            UUID companyId,
            UUID id,
            WarehouseData data
    ) {
        validateEstablishment(
                companyId, data.establishmentId()
        );

        validateUniqueCode(companyId, id, data.code());

        validateMain(
                companyId,
                id,
                data.establishmentId(),
                data.isMain()
        );

        validateCostCenter(
                companyId, data.defaultCostCenterId()
        );

        validateProfitCenter(
                companyId, data.profitCenterId()
        );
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
            String code
    ) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM tenant_risoflin.warehouses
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
                    "Warehouse code already exists"
            );
        }
    }

    private void validateMain(
            UUID companyId,
            UUID id,
            UUID establishmentId,
            boolean isMain
    ) {
        if (!isMain) {
            return;
        }

        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM tenant_risoflin.warehouses
                    WHERE company_id = :companyId
                        AND establishment_id = :establishmentId
                        AND is_main = true
                        AND id <> :id
                        AND deleted_at IS NULL
                )
                """;

        Boolean exists = jdbc.queryForObject(
                sql,
                Map.of(
                        "companyId", companyId,
                        "establishmentId", establishmentId,
                        "id", id
                ),
                Boolean.class
        );

        if (Boolean.TRUE.equals(exists)) {
            throw new MasterException(
                    ErrorCode.UNPROCESSABLE_ENTITY,
                    "Establishment already has a main warehouse"
            );
        }
    }

    private void validateCostCenter(
            UUID companyId,
            Long costCenterId
    ) {
        if (costCenterId == null) {
            return;
        }

        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM tenant_risoflin.cost_centers
                    WHERE company_id = :companyId
                        AND id = :costCenterId
                        AND deleted_at IS NULL
                )
                """;

        Boolean exists = jdbc.queryForObject(
                sql,
                Map.of(
                        "companyId", companyId,
                        "costCenterId", costCenterId
                ),
                Boolean.class
        );

        if (!Boolean.TRUE.equals(exists)) {
            throw new MasterException(
                    ErrorCode.UNPROCESSABLE_ENTITY,
                    "Cost center is not available"
            );
        }
    }

    private void validateProfitCenter(
            UUID companyId,
            Long profitCenterId
    ) {
        if (profitCenterId == null) {
            return;
        }

        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM tenant_risoflin.profit_centers
                    WHERE company_id = :companyId
                        AND id = :profitCenterId
                        AND status = 'ACTIVE'
                        AND deleted_at IS NULL
                )
                """;

        Boolean exists = jdbc.queryForObject(
                sql,
                Map.of(
                        "companyId", companyId,
                        "profitCenterId", profitCenterId
                ),
                Boolean.class
        );

        if (!Boolean.TRUE.equals(exists)) {
            throw new MasterException(
                    ErrorCode.UNPROCESSABLE_ENTITY,
                    "Profit center is not available"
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
                    "Warehouse not found"
            );
        }
    }

    private MapSqlParameterSource writeParameters(
            UUID companyId,
            UUID id,
            String username,
            WarehouseData data
    ) {
        return new MapSqlParameterSource()
                .addValue("companyId", companyId)
                .addValue("id", id)
                .addValue("username", username)
                .addValue(
                        "establishmentId",
                        data.establishmentId()
                )
                .addValue("code", data.code())
                .addValue("name", data.name())
                .addValue("address", data.address(), Types.VARCHAR)
                .addValue(
                        "defaultCostCenterId",
                        data.defaultCostCenterId(),
                        Types.BIGINT
                )
                .addValue(
                        "profitCenterId",
                        data.profitCenterId(),
                        Types.BIGINT
                )
                .addValue("isMain", data.isMain());
    }

    private String resolveSortColumn(String sortBy) {

        if (sortBy == null) {
            return "code";
        }

        // Only known columns are accepted, so the ORDER BY stays injection-safe.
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
