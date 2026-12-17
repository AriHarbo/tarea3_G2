
package com.example.menu.establishment.api;

import com.example.menu.establishment.domain.EstablishmentData;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Represents an establishment create or update request. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EstablishmentRequest(
        String code,
        String name,
        String address,
        String phone,
        Boolean isMain
) {
    public EstablishmentData toDomain() {
        return new EstablishmentData(
                code,
                name,
                address,
                phone,
                isMain
        );
    }
}
