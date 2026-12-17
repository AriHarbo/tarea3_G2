package com.example.menu.documentsequences;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/**
 * JDBC repository for document_sequences.
 */
@Repository
public class DocumentSequenceRepository {

    private static final Set<String> ALLOWED_SORT_COLUMNS = Set.of(
            "id", "document_type", "period_key", "prefix", "reset_policy", "next_value", "is_active", "created_at"
    );

    private final JdbcTemplate jdbc;

    public DocumentSequenceRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<DocumentSequence> rowMapper = (rs, rowNum) -> new DocumentSequence(
            rs.getLong("id"),
            rs.getObject("company_id", UUID.class),
            rs.getString("document_type"),
            rs.getObject("establishment_id", UUID.class),
            rs.getString("period_key"),
            rs.getString("prefix"),
            rs.getShort("padding"),
            rs.getString("reset_policy"),
            rs.getLong("next_value"),
            rs.getBoolean("is_active"),
            rs.getObject("created_at", OffsetDateTime.class),
            rs.getString("created_by"),
            rs.getObject("updated_at", OffsetDateTime.class),
            rs.getString("updated_by")
    );

    public List<DocumentSequence> findAll(UUID companyId, String search, String status, String sortBy, String sortDir, int limit, int offset) {
        String safeSort = ALLOWED_SORT_COLUMNS.contains(sortBy) ? sortBy : "id";
        String safeDir = "desc".equalsIgnoreCase(sortDir) ? "DESC" : "ASC";
        String safeStatus = ("ACTIVE".equals(status) || "INACTIVE".equals(status)) ? status : "ALL";

        String sql = """
                SELECT id, company_id, document_type, establishment_id, period_key, prefix,
                       padding, reset_policy, next_value, is_active,
                       created_at, created_by, updated_at, updated_by
                FROM tenant_risoflin.document_sequences
                WHERE company_id = ?
                  AND deleted_at IS NULL
                  AND (? = 'ALL' OR (? = 'ACTIVE' AND is_active = true) OR (? = 'INACTIVE' AND is_active = false))
                  AND (? = '' OR document_type ILIKE ? OR prefix ILIKE ? OR period_key ILIKE ? OR reset_policy ILIKE ?)
                ORDER BY %s %s
                LIMIT ? OFFSET ?
                """.formatted(safeSort, safeDir);

        String term = search == null ? "" : search.trim();
        String like = "%" + term + "%";

        return jdbc.query(sql, rowMapper, companyId, safeStatus, safeStatus, safeStatus, term, like, like, like, like, limit, offset);
    }

    public long count(UUID companyId, String search, String status) {
        String safeStatus = ("ACTIVE".equals(status) || "INACTIVE".equals(status)) ? status : "ALL";
        String sql = """
                SELECT COUNT(*)
                FROM tenant_risoflin.document_sequences
                WHERE company_id = ?
                  AND deleted_at IS NULL
                  AND (? = 'ALL' OR (? = 'ACTIVE' AND is_active = true) OR (? = 'INACTIVE' AND is_active = false))
                  AND (? = '' OR document_type ILIKE ? OR prefix ILIKE ? OR period_key ILIKE ? OR reset_policy ILIKE ?)
                """;
        String term = search == null ? "" : search.trim();
        String like = "%" + term + "%";
        Long total = jdbc.queryForObject(sql, Long.class, companyId, safeStatus, safeStatus, safeStatus, term, like, like, like, like);
        return total != null ? total : 0L;
    }

    public Optional<DocumentSequence> findById(UUID companyId, Long id) {
        String sql = """
                SELECT id, company_id, document_type, establishment_id, period_key, prefix,
                       padding, reset_policy, next_value, is_active,
                       created_at, created_by, updated_at, updated_by
                FROM tenant_risoflin.document_sequences
                WHERE company_id = ? AND id = ? AND deleted_at IS NULL
                """;
        return jdbc.query(sql, rowMapper, companyId, id).stream().findFirst();
    }

    public boolean existsDuplicate(UUID companyId, String documentType, UUID establishmentId, String periodKey, Long excludeId) {
        // Covers both partial unique indexes: with establishment_id and with establishment_id IS NULL
        String sql = """
                SELECT COUNT(*) > 0
                FROM tenant_risoflin.document_sequences
                WHERE company_id = ?
                  AND document_type = ?
                  AND establishment_id IS NOT DISTINCT FROM ?
                  AND period_key = ?
                  AND deleted_at IS NULL
                  AND (? IS NULL OR id <> ?)
                """;
        Boolean exists = jdbc.queryForObject(sql, Boolean.class,
                companyId, documentType, establishmentId, periodKey, excludeId, excludeId);
        return Boolean.TRUE.equals(exists);
    }

    public Long insert(UUID companyId, DocumentSequenceRequest req, String normalizedPeriodKey, boolean active, String username) {
        String sql = """
                INSERT INTO tenant_risoflin.document_sequences
                    (company_id, document_type, establishment_id, period_key, prefix, padding, reset_policy, next_value, is_active, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """;
        return jdbc.queryForObject(sql, Long.class,
                companyId, req.documentType().trim(), req.establishmentId(), normalizedPeriodKey,
                req.prefix().trim(), req.padding(), req.resetPolicy(), req.nextValue(), active, username);
    }

    public int update(UUID companyId, Long id, DocumentSequenceRequest req, String normalizedPeriodKey, boolean active, String username) {
        String sql = """
                UPDATE tenant_risoflin.document_sequences
                SET document_type = ?,
                    establishment_id = ?,
                    period_key = ?,
                    prefix = ?,
                    padding = ?,
                    reset_policy = ?,
                    is_active = ?,
                    updated_at = now(),
                    updated_by = ?
                WHERE company_id = ? AND id = ? AND deleted_at IS NULL
                """;
        return jdbc.update(sql,
                req.documentType().trim(), req.establishmentId(), normalizedPeriodKey,
                req.prefix().trim(), req.padding(), req.resetPolicy(), active,
                username, companyId, id);
    }

    public int adjustNextValue(UUID companyId, Long id, Long nextValue, String username) {
        String sql = """
                UPDATE tenant_risoflin.document_sequences
                SET next_value = ?,
                    updated_at = now(),
                    updated_by = ?
                WHERE company_id = ? AND id = ? AND deleted_at IS NULL
                """;
        return jdbc.update(sql, nextValue, username, companyId, id);
    }

    public int updateStatus(UUID companyId, Long id, boolean isActive, String username) {
        String sql = """
                UPDATE tenant_risoflin.document_sequences
                SET is_active = ?,
                    updated_at = now(),
                    updated_by = ?
                WHERE company_id = ? AND id = ? AND deleted_at IS NULL
                """;
        return jdbc.update(sql, isActive, username, companyId, id);
    }

    public int softDelete(UUID companyId, Long id, String username) {
        String sql = """
                UPDATE tenant_risoflin.document_sequences
                SET deleted_at = now(),
                    deleted_by = ?
                WHERE company_id = ? AND id = ? AND deleted_at IS NULL
                """;
        return jdbc.update(sql, username, companyId, id);
    }
}