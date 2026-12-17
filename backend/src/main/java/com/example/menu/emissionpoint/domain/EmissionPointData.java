
package com.example.menu.emissionpoint.domain;

import com.example.menu.shared.error.ErrorCode;
import com.example.menu.shared.error.MasterException;

import java.util.UUID;

/** Contains validated emission point data. */
public record EmissionPointData(
        UUID establishmentId,
        String code,
        String name
) {
    public EmissionPointData {

        code = code == null ? "" : code.trim();
        name = name == null ? "" : name.trim();

        if (establishmentId == null) {
            throw invalid("Establishment is required");
        }

        if (!code.matches("[0-9]{3}") || code.equals("000")) {
            throw invalid("Code must be between 001 and 999");
        }

        if (name.isBlank() || name.length() > 100) {
            throw invalid(
                    "Name must contain between 1 and 100 characters"
            );
        }
    }

    private static MasterException invalid(String message) {
        return new MasterException(
                ErrorCode.UNPROCESSABLE_ENTITY,
                message
        );
    }
}
