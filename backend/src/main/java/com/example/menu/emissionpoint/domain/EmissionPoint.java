
package com.example.menu.emissionpoint.domain;

import java.util.UUID;

/** Represents an establishment emission point. */
public record EmissionPoint(
        UUID id,
        UUID establishmentId,
        String code,
        String name,
        boolean isActive
) {
}
