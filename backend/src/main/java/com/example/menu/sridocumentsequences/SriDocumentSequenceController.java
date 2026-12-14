package com.example.menu.sridocumentsequences;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

/**
 * REST endpoints for SRI document sequences (no delete endpoint; uses adjust permission).
 */
@RestController
@RequestMapping("/api/v1/sri-document-sequences")
public class SriDocumentSequenceController {

    private final SriDocumentSequenceService service;

    public SriDocumentSequenceController(SriDocumentSequenceService service) {
        this.service = service;
    }

    @GetMapping
    public Map<String, Object> list(
            @RequestHeader("X-Company-Id") UUID companyId, // TODO (Persona 1): replace with token context
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.list(companyId, search, sortBy, sortDir, page, size);
    }

    @GetMapping("/{id}")
    public SriDocumentSequence getById(
            @RequestHeader("X-Company-Id") UUID companyId, // TODO (Persona 1): replace with token context
            @PathVariable Long id
    ) {
        return service.getById(companyId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SriDocumentSequence create(
            @RequestHeader("X-Company-Id") UUID companyId, // TODO (Persona 1): replace with token context
            @RequestHeader(value = "X-Username", defaultValue = "system") String username,
            @Valid @RequestBody SriDocumentSequenceRequest request
    ) {
        return service.create(companyId, request, username);
    }

    @PutMapping("/{id}")
    public SriDocumentSequence update(
            @RequestHeader("X-Company-Id") UUID companyId, // TODO (Persona 1): replace with token context
            @RequestHeader(value = "X-Username", defaultValue = "system") String username,
            @PathVariable Long id,
            @Valid @RequestBody SriDocumentSequenceRequest request
    ) {
        return service.update(companyId, id, request, username);
    }

    @PatchMapping("/{id}/adjust")
    public SriDocumentSequence adjust(
            @RequestHeader("X-Company-Id") UUID companyId, // TODO (Persona 1): replace with token context
            @RequestHeader(value = "X-Username", defaultValue = "system") String username,
            @PathVariable Long id,
            @Valid @RequestBody AdjustSriSequenceRequest request
    ) {
        // TODO (Persona 1): enforce configuration.sequences.adjust permission
        return service.adjust(companyId, id, request, username);
    }

    @GetMapping("/document-types")
    public List<SriDocumentTypeOption> listSriDocumentTypes() {
        return service.listSriDocumentTypes();
    }
}