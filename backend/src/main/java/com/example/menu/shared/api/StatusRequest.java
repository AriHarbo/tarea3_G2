
package com.example.menu.shared.api;

import com.example.menu.shared.error.ErrorCode;
import com.example.menu.shared.error.MasterException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Represents a master data status change. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StatusRequest(Boolean isActive) {

    public boolean activeValue() {

        if (isActive == null) {
            throw new MasterException(
                    ErrorCode.UNPROCESSABLE_ENTITY,
                    "Active status is required"
            );
        }

        return isActive;
    }
}
