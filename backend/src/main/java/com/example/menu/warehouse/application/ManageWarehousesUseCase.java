
package com.example.menu.warehouse.application;

import com.example.menu.warehouse.domain.Warehouse;
import com.example.menu.warehouse.domain.WarehouseData;
import com.example.menu.warehouse.domain.WarehouseRepository;

import java.util.UUID;

/**
 - Create, edit, change status and logically delete warehouses.
 */
public final class ManageWarehousesUseCase {

    private final WarehouseRepository repository;

    public ManageWarehousesUseCase(
            WarehouseRepository repository
    ) {
        this.repository = repository;
    }

    public Warehouse findById(UUID companyId, UUID id) {
        return repository.findById(companyId, id);
    }

    public Warehouse create(
            UUID companyId,
            String username,
            WarehouseData data
    ) {
        return repository.create(companyId, username, data);
    }

    public Warehouse update(
            UUID companyId,
            UUID id,
            String username,
            WarehouseData data
    ) {
        return repository.update(companyId, id, username, data);
    }

    public Warehouse changeStatus(
            UUID companyId,
            UUID id,
            String username,
            boolean isActive
    ) {
        return repository.changeStatus(
                companyId, id, username, isActive
        );
    }

    public void delete(
            UUID companyId,
            UUID id,
            String username
    ) {
        repository.delete(companyId, id, username);
    }
}
