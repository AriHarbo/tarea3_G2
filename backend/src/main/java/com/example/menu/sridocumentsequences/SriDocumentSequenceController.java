package com.example.menu.sridocumentsequences;

import java.util.List;
import java.util.Map;

import com.example.menu.identity.domain.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(required = false) String direction,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        String effectiveDir = (direction != null && !direction.isBlank()) ? direction : sortDir;
        return service.list(user.companyId(), search, sortBy, effectiveDir, page, size);
    }

    @GetMapping("/{id}")
    public SriDocumentSequence getById(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id
    ) {
        return service.getById(user.companyId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SriDocumentSequence create(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody SriDocumentSequenceRequest request
    ) {
        return service.create(user.companyId(), request, user.username());
    }

    @PutMapping("/{id}")
    public SriDocumentSequence update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id,
            @Valid @RequestBody SriDocumentSequenceRequest request
    ) {
        return service.update(user.companyId(), id, request, user.username());
    }

    @PatchMapping("/{id}/adjust")
    public SriDocumentSequence adjust(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id,
            @Valid @RequestBody AdjustSriSequenceRequest request
    ) {
        return service.adjust(user.companyId(), id, request, user.username());
    }

    @GetMapping("/document-types")
    public List<SriDocumentTypeOption> listSriDocumentTypes() {
        return service.listSriDocumentTypes();
    }
}