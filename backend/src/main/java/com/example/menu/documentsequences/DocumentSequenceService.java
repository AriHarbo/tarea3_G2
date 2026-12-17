package com.example.menu.documentsequences;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Business logic for internal document sequences.
 */
@Service
public class DocumentSequenceService {

    private final DocumentSequenceRepository repository;

    public DocumentSequenceService(DocumentSequenceRepository repository) {
        this.repository = repository;
    }

    public Map<String, Object> list(UUID companyId, String search, String status, String sortBy, String sortDir, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = safePage * safeSize;
        String safeStatus = status == null ? "ALL" : status.trim().toUpperCase();

        List<DocumentSequence> items = repository.findAll(companyId, search, safeStatus, sortBy, sortDir, safeSize, offset);
        long total = repository.count(companyId, search, safeStatus);

        return Map.of(
                "content", items,
                "page", safePage,
                "size", safeSize,
                "totalElements", total,
                "totalPages", (int) Math.ceil((double) total / safeSize)
        );
    }

    public DocumentSequence getById(UUID companyId, Long id) {
        return repository.findById(companyId, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Secuencia de documento no encontrada"));
    }

    public DocumentSequence create(UUID companyId, DocumentSequenceRequest req, String username) {
        String periodKey = normalizeAndValidatePeriodKey(req.resetPolicy(), req.periodKey());
        boolean active = req.isActive() == null || req.isActive();

        if (repository.existsDuplicate(companyId, req.documentType().trim(), req.establishmentId(), periodKey, null)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe una secuencia activa para ese tipo de documento, establecimiento y período");
        }

        Long id = repository.insert(companyId, req, periodKey, active, username);
        return getById(companyId, id);
    }

    public DocumentSequence update(UUID companyId, Long id, DocumentSequenceRequest req, String username) {
        DocumentSequence existing = getById(companyId, id);
        String periodKey = normalizeAndValidatePeriodKey(req.resetPolicy(), req.periodKey());
        boolean active = req.isActive() != null ? req.isActive() : existing.isActive();

        if (repository.existsDuplicate(companyId, req.documentType().trim(), req.establishmentId(), periodKey, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe una secuencia activa para ese tipo de documento, establecimiento y período");
        }

        repository.update(companyId, id, req, periodKey, active, username);
        return getById(companyId, id);
    }

    public DocumentSequence adjust(UUID companyId, Long id, AdjustDocumentSequenceRequest req, String username) {
        getById(companyId, id);
        repository.adjustNextValue(companyId, id, req.nextValue(), username);
        return getById(companyId, id);
    }

    public DocumentSequence toggleStatus(UUID companyId, Long id, boolean isActive, String username) {
        getById(companyId, id);
        repository.updateStatus(companyId, id, isActive, username);
        return getById(companyId, id);
    }

    public void delete(UUID companyId, Long id, String username) {
        getById(companyId, id);
        repository.softDelete(companyId, id, username);
    }

    private String normalizeAndValidatePeriodKey(String resetPolicy, String rawPeriodKey) {
        String key = rawPeriodKey == null ? "" : rawPeriodKey.trim();
        if ("NEVER".equals(resetPolicy)) {
            return "";
        }
        if ("YEARLY".equals(resetPolicy) && !key.matches("\\d{4}")) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Para política YEARLY la clave de período debe tener formato YYYY (ej. 2026)");
        }
        if ("MONTHLY".equals(resetPolicy) && !key.matches("\\d{4}-(0[1-9]|1[0-2])")) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Para política MONTHLY la clave de período debe tener formato YYYY-MM (ej. 2026-12)");
        }
        return key;
    }
}