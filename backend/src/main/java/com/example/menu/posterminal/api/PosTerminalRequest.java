
package com.example.menu.posterminal.api;

import com.example.menu.posterminal.domain.PosTerminalData;
import com.example.menu.posterminal.domain.PosTerminalStatus;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

/**
 - Request body for creating or editing a POS terminal.
 Unknown fields are ignored so the frontend cannot inject extra columns.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PosTerminalRequest(
        UUID emissionPointId,
        String code,
        String name,
        String status
) {
    public PosTerminalData toDomain() {
        return new PosTerminalData(
                emissionPointId,
                code,
                name,
                resolveStatus(status)
        );
    }

    private static PosTerminalStatus resolveStatus(String status) {

        if (status == null || status.isBlank()) {
            return PosTerminalStatus.ACTIVE;
        }

        return PosTerminalStatus.from(status);
    }
}
