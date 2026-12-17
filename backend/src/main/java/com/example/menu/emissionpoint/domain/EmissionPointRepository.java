
package com.example.menu.emissionpoint.domain;

import com.example.menu.shared.domain.PageQuery;
import com.example.menu.shared.domain.PageResult;

import java.util.UUID;

/** Defines emission point persistence operations. */
public interface EmissionPointRepository {

    PageResult<EmissionPoint> findAll(
            UUID companyId,
            UUID establishmentId,
            PageQuery query
    );

    EmissionPoint findById(UUID companyId, UUID id);

    EmissionPoint create(
            UUID companyId,
            String username,
            EmissionPointData data
    );

    EmissionPoint update(
            UUID companyId,
            UUID id,
            String username,
            EmissionPointData data
    );

    EmissionPoint changeStatus(
            UUID companyId,
            UUID id,
            String username,
            boolean isActive
    );

    void delete(
            UUID companyId,
            UUID id,
            String username
    );
}
