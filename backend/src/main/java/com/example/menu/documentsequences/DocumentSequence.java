package com.example.menu.documentsequences;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Domain model representing a row in document_sequences.
 */
public record DocumentSequence(
        Long id,
        UUID companyId,
        String documentType,
        UUID establishmentId,
        String periodKey,
        String prefix,
        Short padding,
        String resetPolicy,
        Long nextValue,
        Boolean isActive,
        OffsetDateTime createdAt,
        String createdBy,
        OffsetDateTime updatedAt,
        String updatedBy
) {}