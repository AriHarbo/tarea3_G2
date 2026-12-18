
package com.example.menu.warehouse.domain;

import com.example.menu.shared.error.ErrorCode;
import com.example.menu.shared.error.MasterException;

import java.util.UUID;

/**
 - Validated warehouse data.
 Trim and length checks happen here; optional centers stay null when omitted.
 */
public record WarehouseData(
        UUID establishmentId,
        String code,
        String name,
        String address,
        Long defaultCostCenterId,
        Long profitCenterId,
        boolean isMain
) {
    public WarehouseData {

        code = code == null ? "" : code.trim();
        name = name == null ? "" : name.trim();
        address = address == null || address.isBlank()
                ? null
                : address.trim();

        if (establishmentId == null) {
            throw invalid("Establishment is required");
        }

        if (code.isBlank() || code.length() > 20) {
            throw invalid(
                    "Code must contain between 1 and 20 characters"
            );
        }

        if (name.isBlank() || name.length() > 100) {
            throw invalid(
                    "Name must contain between 1 and 100 characters"
            );
        }

        if (defaultCostCenterId != null
                && defaultCostCenterId <= 0) {
            throw invalid("Default cost center is invalid");
        }

        if (profitCenterId != null && profitCenterId <= 0) {
            throw invalid("Profit center is invalid");
        }
    }

    private static MasterException invalid(String message) {
        return new MasterException(
                ErrorCode.UNPROCESSABLE_ENTITY,
                message
        );
    }
}
