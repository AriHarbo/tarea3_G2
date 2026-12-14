package com.example.menu.documentsequences;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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
 * REST endpoints for internal document sequences.
 */
@RestController
@RequestMapping("/api/v1/document-sequences")
public class DocumentSequenceController {

    private final DocumentSequenceService service;

    public DocumentSequenceController(DocumentSequenceService service) {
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
    public DocumentSequence getById(
            @RequestHeader("X-Company-Id") UUID companyId, // TODO (Persona 1): replace with token context
            @PathVariable Long id
    ) {
        return service.getById(companyId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentSequence create(
            @RequestHeader("X-Company-Id") UUID companyId, // TODO (Persona 1): replace with token context
            @RequestHeader(value = "X-Username", defaultValue = "system") String username,
            @Valid @RequestBody DocumentSequenceRequest request
    ) {
        return service.create(companyId, request, username);
    }

    @PutMapping("/{id}")
    public DocumentSequence update(
            @RequestHeader("X-Company-Id") UUID companyId, // TODO (Persona 1): replace with token context
            @RequestHeader(value = "X-Username", defaultValue = "system") String username,
            @PathVariable Long id,
            @Valid @RequestBody DocumentSequenceRequest request
    ) {
        return service.update(companyId, id, request, username);
    }

    @PatchMapping("/{id}/adjust")
    public DocumentSequence adjust(
            @RequestHeader("X-Company-Id") UUID companyId, // TODO (Persona 1): replace with token context
            @RequestHeader(value = "X-Username", defaultValue = "system") String username,
            @PathVariable Long id,
            @Valid @RequestBody AdjustDocumentSequenceRequest request
    ) {
        // TODO (Persona 1): enforce configuration.sequences.adjust permission
        return service.adjust(companyId, id, request, username);
    }

    @PatchMapping("/{id}/status")
    public DocumentSequence toggleStatus(
            @RequestHeader("X-Company-Id") UUID companyId, // TODO (Persona 1): replace with token context
            @RequestHeader(value = "X-Username", defaultValue = "system") String username,
            @PathVariable Long id,
            @RequestParam boolean active
    ) {
        return service.toggleStatus(companyId, id, active, username);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @RequestHeader("X-Company-Id") UUID companyId, // TODO (Persona 1): replace with token context
            @RequestHeader(value = "X-Username", defaultValue = "system") String username,
            @PathVariable Long id
    ) {
        service.delete(companyId, id, username);
    }
}