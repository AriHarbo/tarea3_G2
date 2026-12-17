
package com.example.menu.emissionpoint.api;

import com.example.menu.emissionpoint.domain.ManageEmissionPointsUseCase;
import com.example.menu.emissionpoint.domain.EmissionPoint;
import com.example.menu.identity.domain.AuthenticatedUser;
import com.example.menu.shared.api.StatusRequest;
import com.example.menu.shared.domain.PageQuery;
import com.example.menu.shared.domain.PageResult;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/** Exposes emission point REST operations. */
@RestController
@RequestMapping("/api/v1/emission-points")
public class EmissionPointController {

    private final ManageEmissionPointsUseCase manageEmissionPoints;

    public EmissionPointController(
            ManageEmissionPointsUseCase manageEmissionPoints
    ) {
        this.manageEmissionPoints = manageEmissionPoints;
    }

    @GetMapping
    public PageResult<EmissionPoint> list(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) UUID establishmentId,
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

        return manageEmissionPoints.findAll(
                user.companyId(),
                establishmentId,
                query
        );
    }

    @GetMapping("/{id}")
    public EmissionPoint findById(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id
    ) {
        return manageEmissionPoints.findById(
                user.companyId(),
                id
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmissionPoint create(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestBody EmissionPointRequest request
    ) {
        return manageEmissionPoints.create(
                user.companyId(),
                user.username(),
                request.toDomain()
        );
    }

    @PutMapping("/{id}")
    public EmissionPoint update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestBody EmissionPointRequest request
    ) {
        return manageEmissionPoints.update(
                user.companyId(),
                id,
                user.username(),
                request.toDomain()
        );
    }

    @PatchMapping("/{id}/status")
    public EmissionPoint changeStatus(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestBody StatusRequest request
    ) {
        return manageEmissionPoints.changeStatus(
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
        manageEmissionPoints.delete(
                user.companyId(),
                id,
                user.username()
        );

        return Map.of("deleted", true);
    }
}
