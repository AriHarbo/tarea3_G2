package com.example.menu.sridocumentsequences;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Business logic for SRI document sequences.
 */
@Service
public class SriDocumentSequenceService {

    private final SriDocumentSequenceRepository repository;

    public SriDocumentSequenceService(SriDocumentSequenceRepository repository) {
        this.repository = repository;
    }

    public Map<String, Object> list(UUID companyId, String search, String sortBy, String sortDir, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = safePage * safeSize;

        List<SriDocumentSequence> items = repository.findAll(companyId, search, sortBy, sortDir, safeSize, offset);
        long total = repository.count(companyId, search);

        // Matches standard paginated response; align keys with Persona 1's api-contract.md once published
        return Map.of(
                "content", items,
                "page", safePage,
                "size", safeSize,
                "totalElements", total,
                "totalPages", (int) Math.ceil((double) total / safeSize)
        );
    }

    public SriDocumentSequence getById(UUID companyId, Long id) {
        return repository.findById(companyId, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Secuencial SRI no encontrado"));
    }

    public SriDocumentSequence create(UUID companyId, SriDocumentSequenceRequest req, String username) {
        if (repository.existsDuplicate(companyId, req.emissionPointId(), req.sriDocumentTypeId(), null)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un secuencial activo para este punto de emisión y tipo de comprobante SRI");
        }
        Long id = repository.insert(companyId, req, username);
        return getById(companyId, id);
    }

    public SriDocumentSequence update(UUID companyId, Long id, SriDocumentSequenceRequest req, String username) {
        getById(companyId, id);
        if (repository.existsDuplicate(companyId, req.emissionPointId(), req.sriDocumentTypeId(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un secuencial activo para este punto de emisión y tipo de comprobante SRI");
        }
        repository.update(companyId, id, req, username);
        return getById(companyId, id);
    }

    public SriDocumentSequence adjust(UUID companyId, Long id, AdjustSriSequenceRequest req, String username) {
        getById(companyId, id);
        repository.adjustSequence(companyId, id, req.currentSequence(), username);
        return getById(companyId, id);
    }

    public List<SriDocumentTypeOption> listSriDocumentTypes() {
        return repository.findAllSriDocumentTypes();
    }
}