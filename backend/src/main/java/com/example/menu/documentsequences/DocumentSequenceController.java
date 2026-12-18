package com.example.menu.documentsequences;

import java.util.Map;

import com.example.menu.identity.domain.AuthenticatedUser;
import com.example.menu.shared.api.StatusRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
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
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(required = false) String direction,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        String effectiveDir = (direction != null && !direction.isBlank()) ? direction : sortDir;
        return service.list(user.companyId(), search, status, sortBy, effectiveDir, page, size);
    }

    @GetMapping("/{id}")
    public DocumentSequence getById(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id
    ) {
        return service.getById(user.companyId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentSequence create(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody DocumentSequenceRequest request
    ) {
        return service.create(user.companyId(), request, user.username());
    }

    @PutMapping("/{id}")
    public DocumentSequence update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id,
            @Valid @RequestBody DocumentSequenceRequest request
    ) {
        return service.update(user.companyId(), id, request, user.username());
    }

    @PatchMapping("/{id}/adjust")
    public DocumentSequence adjust(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id,
            @Valid @RequestBody AdjustDocumentSequenceRequest request
    ) {
        return service.adjust(user.companyId(), id, request, user.username());
    }

    @PatchMapping("/{id}/status")
    public DocumentSequence toggleStatus(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id,
            @RequestBody StatusRequest request
    ) {
        return service.toggleStatus(user.companyId(), id, request.activeValue(), user.username());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id
    ) {
        service.delete(user.companyId(), id, user.username());
    }
}