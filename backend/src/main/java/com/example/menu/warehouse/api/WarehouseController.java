
package com.example.menu.warehouse.api;

import com.example.menu.identity.domain.AuthenticatedUser;
import com.example.menu.shared.api.StatusRequest;
import com.example.menu.shared.domain.PageQuery;
import com.example.menu.shared.domain.PageResult;
import com.example.menu.warehouse.application.ListWarehousesUseCase;
import com.example.menu.warehouse.application.ManageWarehousesUseCase;
import com.example.menu.warehouse.domain.Warehouse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/**
 - Warehouse endpoints: list, detail, create, edit, status change and logical delete.
 The company always comes from the token, never from the request.
 */
@RestController
@RequestMapping("/api/v1/warehouses")
public class WarehouseController {

    private final ListWarehousesUseCase listWarehouses;
    private final ManageWarehousesUseCase manageWarehouses;

    public WarehouseController(
            ListWarehousesUseCase listWarehouses,
            ManageWarehousesUseCase manageWarehouses
    ) {
        this.listWarehouses = listWarehouses;
        this.manageWarehouses = manageWarehouses;
    }

    @GetMapping
    public PageResult<Warehouse> list(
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

        return listWarehouses.execute(
                user.companyId(),
                establishmentId,
                query
        );
    }

    @GetMapping("/{id}")
    public Warehouse findById(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id
    ) {
        return manageWarehouses.findById(
                user.companyId(),
                id
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Warehouse create(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestBody WarehouseRequest request
    ) {
        return manageWarehouses.create(
                user.companyId(),
                user.username(),
                request.toDomain()
        );
    }

    @PutMapping("/{id}")
    public Warehouse update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestBody WarehouseRequest request
    ) {
        return manageWarehouses.update(
                user.companyId(),
                id,
                user.username(),
                request.toDomain()
        );
    }

    @PatchMapping("/{id}/status")
    public Warehouse changeStatus(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestBody StatusRequest request
    ) {
        return manageWarehouses.changeStatus(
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
        manageWarehouses.delete(
                user.companyId(),
                id,
                user.username()
        );

        return Map.of("deleted", true);
    }
}
