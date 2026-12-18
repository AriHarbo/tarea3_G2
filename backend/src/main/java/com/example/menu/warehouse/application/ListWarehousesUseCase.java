
package com.example.menu.warehouse.application;

import com.example.menu.shared.domain.PageQuery;
import com.example.menu.shared.domain.PageResult;
import com.example.menu.warehouse.domain.Warehouse;
import com.example.menu.warehouse.domain.WarehouseRepository;

import java.util.UUID;

/**
 - Lists warehouses of one company, optionally filtered by establishment.
 */
public final class ListWarehousesUseCase {

    private final WarehouseRepository repository;

    public ListWarehousesUseCase(
            WarehouseRepository repository
    ) {
        this.repository = repository;
    }

    public PageResult<Warehouse> execute(
            UUID companyId,
            UUID establishmentId,
            PageQuery query
    ) {
        return repository.findAll(
                companyId, establishmentId, query
        );
    }
}
