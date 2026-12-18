
package com.example.menu.posterminal.domain;

import com.example.menu.shared.error.ErrorCode;
import com.example.menu.shared.error.MasterException;

import java.util.Locale;

/**
 - Allowed states of a POS terminal.
 Values are stored as text, so parsing is case-insensitive.
 */
public enum PosTerminalStatus {

    ACTIVE,
    INACTIVE,
    MAINTENANCE;

    public static PosTerminalStatus from(String value) {

        if (value == null || value.isBlank()) {
            throw new MasterException(
                    ErrorCode.UNPROCESSABLE_ENTITY,
                    "Status is required"
            );
        }

        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new MasterException(
                    ErrorCode.UNPROCESSABLE_ENTITY,
                    "Status must be ACTIVE, INACTIVE or MAINTENANCE"
            );
        }
    }
}
