
package com.example.menu.warehouse.domain;

import java.util.UUID;

/**
 - Warehouse of a company, always attached to one establishment.
 */
public record Warehouse(
        UUID id,
        UUID establishmentId,
        String code,
        String name,
        String address,
        Long defaultCostCenterId,
        Long profitCenterId,
        boolean isMain,
        boolean isActive
) {
}
