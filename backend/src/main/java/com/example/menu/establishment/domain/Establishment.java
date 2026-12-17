
package com.example.menu.establishment.domain;

import java.util.UUID;

/** Represents a company establishment. */
public record Establishment(
        UUID id,
        String code,
        String name,
        String address,
        String phone,
        boolean isMain,
        boolean isActive
) {
}
