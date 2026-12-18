package com.example.menu.sridocumentsequences;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Domain model representing a row in sri_document_sequences.
 */
public record SriDocumentSequence(
        Long id,
        UUID companyId,
        UUID emissionPointId,
        Long sriDocumentTypeId,
        Long currentSequence,
        OffsetDateTime createdAt,
        String createdBy,
        OffsetDateTime updatedAt,
        String updatedBy
) {}