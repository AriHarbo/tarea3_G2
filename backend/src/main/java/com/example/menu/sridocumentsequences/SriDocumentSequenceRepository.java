package com.example.menu.sridocumentsequences;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/**
 * JDBC repository for sri_document_sequences and public.sri_document_types catalog.
 */
@Repository
public class SriDocumentSequenceRepository {

    private static final Set<String> ALLOWED_SORT_COLUMNS = Set.of(
            "id", "emission_point_id", "sri_document_type_id", "current_sequence", "created_at"
    );

    private final JdbcTemplate jdbc;

    public SriDocumentSequenceRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<SriDocumentSequence> rowMapper = (rs, rowNum) -> new SriDocumentSequence(
            rs.getLong("id"),
            rs.getObject("company_id", UUID.class),
            rs.getObject("emission_point_id", UUID.class),
            rs.getLong("sri_document_type_id"),
            rs.getLong("current_sequence"),
            rs.getObject("created_at", OffsetDateTime.class),
            rs.getString("created_by"),
            rs.getObject("updated_at", OffsetDateTime.class),
            rs.getString("updated_by")
    );

    public List<SriDocumentSequence> findAll(UUID companyId, String search, String sortBy, String sortDir, int limit, int offset) {
        String safeSort = ALLOWED_SORT_COLUMNS.contains(sortBy) ? sortBy : "id";
        String safeDir = "desc".equalsIgnoreCase(sortDir) ? "DESC" : "ASC";

        String sql = """
                SELECT id, company_id, emission_point_id, sri_document_type_id, current_sequence,
                       created_at, created_by, updated_at, updated_by
                FROM tenant_risoflin.sri_document_sequences
                WHERE company_id = ?
                  AND deleted_at IS NULL
                  AND (? = '' OR CAST(current_sequence AS TEXT) ILIKE ? OR CAST(sri_document_type_id AS TEXT) ILIKE ?)
                ORDER BY %s %s
                LIMIT ? OFFSET ?
                """.formatted(safeSort, safeDir);

        String term = search == null ? "" : search.trim();
        String like = "%" + term + "%";

        return jdbc.query(sql, rowMapper, companyId, term, like, like, limit, offset);
    }

    public long count(UUID companyId, String search) {
        String sql = """
                SELECT COUNT(*)
                FROM tenant_risoflin.sri_document_sequences
                WHERE company_id = ?
                  AND deleted_at IS NULL
                  AND (? = '' OR CAST(current_sequence AS TEXT) ILIKE ? OR CAST(sri_document_type_id AS TEXT) ILIKE ?)
                """;
        String term = search == null ? "" : search.trim();
        String like = "%" + term + "%";
        Long total = jdbc.queryForObject(sql, Long.class, companyId, term, like, like);
        return total != null ? total : 0L;
    }

    public Optional<SriDocumentSequence> findById(UUID companyId, Long id) {
        String sql = """
                SELECT id, company_id, emission_point_id, sri_document_type_id, current_sequence,
                       created_at, created_by, updated_at, updated_by
                FROM tenant_risoflin.sri_document_sequences
                WHERE company_id = ? AND id = ? AND deleted_at IS NULL
                """;
        return jdbc.query(sql, rowMapper, companyId, id).stream().findFirst();
    }

    public boolean existsDuplicate(UUID companyId, UUID emissionPointId, Long sriDocumentTypeId, Long excludeId) {
        String sql = """
                SELECT COUNT(*) > 0
                FROM tenant_risoflin.sri_document_sequences
                WHERE company_id = ?
                  AND emission_point_id = ?
                  AND sri_document_type_id = ?
                  AND deleted_at IS NULL
                  AND (? IS NULL OR id <> ?)
                """;
        Boolean exists = jdbc.queryForObject(sql, Boolean.class, companyId, emissionPointId, sriDocumentTypeId, excludeId, excludeId);
        return Boolean.TRUE.equals(exists);
    }

    public Long insert(UUID companyId, SriDocumentSequenceRequest req, String username) {
        String sql = """
                INSERT INTO tenant_risoflin.sri_document_sequences
                    (company_id, emission_point_id, sri_document_type_id, current_sequence, created_by)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """;
        return jdbc.queryForObject(sql, Long.class,
                companyId, req.emissionPointId(), req.sriDocumentTypeId(), req.currentSequence(), username);
    }

    public int update(UUID companyId, Long id, SriDocumentSequenceRequest req, String username) {
        String sql = """
                UPDATE tenant_risoflin.sri_document_sequences
                SET emission_point_id = ?,
                    sri_document_type_id = ?,
                    updated_at = now(),
                    updated_by = ?
                WHERE company_id = ? AND id = ? AND deleted_at IS NULL
                """;
        return jdbc.update(sql,
                req.emissionPointId(), req.sriDocumentTypeId(), username, companyId, id);
    }

    public int adjustSequence(UUID companyId, Long id, Long newSequence, String username) {
        String sql = """
                UPDATE tenant_risoflin.sri_document_sequences
                SET current_sequence = ?,
                    updated_at = now(),
                    updated_by = ?
                WHERE company_id = ? AND id = ? AND deleted_at IS NULL
                """;
        return jdbc.update(sql, newSequence, username, companyId, id);
    }

    public List<SriDocumentTypeOption> findAllSriDocumentTypes() {
        String sql = """
                SELECT id, code, name
                FROM public.sri_document_types
                ORDER BY code ASC
                """;
        return jdbc.query(sql, (rs, rowNum) -> new SriDocumentTypeOption(
                rs.getLong("id"),
                rs.getString("code"),
                rs.getString("name")
        ));
    }
}