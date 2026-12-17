
package com.example.menu.emissionpoint.api;

import com.example.menu.emissionpoint.domain.EmissionPointData;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

/** Represents an emission point create or update request. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EmissionPointRequest(
        UUID establishmentId,
        String code,
        String name
) {
    public EmissionPointData toDomain() {
        return new EmissionPointData(
                establishmentId,
                code,
                name
        );
    }
}
