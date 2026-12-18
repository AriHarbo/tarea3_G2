
package com.example.menu.warehouse.api;

import com.example.menu.warehouse.domain.WarehouseData;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

/**
 - Request body for creating or editing a warehouse.
 Unknown fields are ignored so the frontend cannot inject extra columns.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WarehouseRequest(
        UUID establishmentId,
        String code,
        String name,
        String address,
        Long defaultCostCenterId,
        Long profitCenterId,
        Boolean isMain
) {
    public WarehouseData toDomain() {
        return new WarehouseData(
                establishmentId,
                code,
                name,
                address,
                defaultCostCenterId,
                profitCenterId,
                Boolean.TRUE.equals(isMain)
        );
    }
}
