
package com.example.menu.establishment.api;

import com.example.menu.establishment.application.ListEstablishmentsUseCase;
import com.example.menu.establishment.application.ManageEstablishmentsUseCase;
import com.example.menu.establishment.domain.Establishment;
import com.example.menu.identity.domain.AuthenticatedUser;
import com.example.menu.shared.api.StatusRequest;
import com.example.menu.shared.domain.PageQuery;
import com.example.menu.shared.domain.PageResult;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/** Exposes establishment REST operations. */
@RestController
@RequestMapping("/api/v1/establishments")
public class EstablishmentController {

    private final ListEstablishmentsUseCase listEstablishments;
    private final ManageEstablishmentsUseCase manageEstablishments;

    public EstablishmentController(
            ListEstablishmentsUseCase listEstablishments,
            ManageEstablishmentsUseCase manageEstablishments
    ) {
        this.listEstablishments = listEstablishments;
        this.manageEstablishments = manageEstablishments;
    }

    @GetMapping
    public PageResult<Establishment> list(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "code") String sortBy,
            @RequestParam(defaultValue = "ASC") String direction
    ) {
        PageQuery query = new PageQuery(
                page,
                size,
                search,
                status,
                sortBy,
                direction
        );

        return listEstablishments.execute(
                user.companyId(),
                query
        );
    }

    @GetMapping("/{id}")
    public Establishment findById(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id
    ) {
        return manageEstablishments.findById(
                user.companyId(),
                id
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Establishment create(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestBody EstablishmentRequest request
    ) {
        return manageEstablishments.create(
                user.companyId(),
                user.username(),
                request.toDomain()
        );
    }

    @PutMapping("/{id}")
    public Establishment update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestBody EstablishmentRequest request
    ) {
        return manageEstablishments.update(
                user.companyId(),
                id,
                user.username(),
                request.toDomain()
        );
    }

    @PatchMapping("/{id}/status")
    public Establishment changeStatus(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestBody StatusRequest request
    ) {
        return manageEstablishments.changeStatus(
                user.companyId(),
                id,
                user.username(),
                request.activeValue()
        );
    }

    @DeleteMapping("/{id}")
    public Map<String, Boolean> delete(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id
    ) {
        manageEstablishments.delete(
                user.companyId(),
                id,
                user.username()
        );

        return Map.of("deleted", true);
    }
}
