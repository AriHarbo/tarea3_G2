
package com.example.menu.establishment.domain;

import com.example.menu.shared.error.ErrorCode;
import com.example.menu.shared.error.MasterException;

/** Contains validated establishment data. */
public record EstablishmentData(
        String code,
        String name,
        String address,
        String phone,
        Boolean isMain
) {
    public EstablishmentData {

        code = code == null ? "" : code.trim();
        name = name == null ? "" : name.trim();
        address = address == null ? "" : address.trim();
        phone = phone == null ? null : phone.trim();

        if (!code.matches("[0-9]{3}") || code.equals("000")) {
            throw invalid("Code must be between 001 and 999");
        }

        if (name.isBlank() || name.length() > 150) {
            throw invalid("Name must contain between 1 and 150 characters");
        }

        if (address.isBlank()) {
            throw invalid("Address is required");
        }

        if (phone != null && phone.length() > 20) {
            throw invalid("Phone cannot exceed 20 characters");
        }

        if (phone != null && phone.isBlank()) {
            phone = null;
        }

        if (isMain == null) {
            throw invalid("Main establishment indicator is required");
        }
    }

    private static MasterException invalid(String message) {
        return new MasterException(
                ErrorCode.UNPROCESSABLE_ENTITY,
                message
        );
    }
}
