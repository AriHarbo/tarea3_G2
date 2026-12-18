
package com.example.menu.posterminal.domain;

import com.example.menu.shared.error.ErrorCode;
import com.example.menu.shared.error.MasterException;

import java.util.UUID;

/**
 - Validated POS terminal data.
 Trim and length checks happen here so the adapter only writes clean values.
 */
public record PosTerminalData(
        UUID emissionPointId,
        String code,
        String name,
        PosTerminalStatus status
) {
    public PosTerminalData {

        code = code == null ? "" : code.trim();
        name = name == null ? "" : name.trim();

        if (emissionPointId == null) {
            throw invalid("Emission point is required");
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

        if (status == null) {
            throw invalid("Status is required");
        }
    }

    private static MasterException invalid(String message) {
        return new MasterException(
                ErrorCode.UNPROCESSABLE_ENTITY,
                message
        );
    }
}
