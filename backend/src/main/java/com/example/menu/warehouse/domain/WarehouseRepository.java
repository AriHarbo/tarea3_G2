
package com.example.menu.warehouse.domain;

import com.example.menu.shared.domain.PageQuery;
import com.example.menu.shared.domain.PageResult;

import java.util.UUID;

/**
 - Persistence operations for warehouses.
 */
public interface WarehouseRepository {

    PageResult<Warehouse> findAll(
            UUID companyId,
            UUID establishmentId,
            PageQuery query
    );

    Warehouse findById(
            UUID companyId,
            UUID id
    );

    Warehouse create(
            UUID companyId,
            String username,
            WarehouseData data
    );

    Warehouse update(
            UUID companyId,
            UUID id,
            String username,
            WarehouseData data
    );

    Warehouse changeStatus(
            UUID companyId,
            UUID id,
            String username,
            boolean isActive
    );

    void delete(
            UUID companyId,
            UUID id,
            String username
    );
}
