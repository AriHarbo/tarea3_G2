
package com.example.menu.emissionpoint.domain;

import com.example.menu.shared.domain.PageQuery;
import com.example.menu.shared.domain.PageResult;

import java.util.UUID;

/** Manages emission point operations. */
public final class ManageEmissionPointsUseCase {

    private final EmissionPointRepository repository;

    public ManageEmissionPointsUseCase(
            EmissionPointRepository repository
    ) {
        this.repository = repository;
    }

    public PageResult<EmissionPoint> findAll(
            UUID companyId,
            UUID establishmentId,
            PageQuery query
    ) {
        return repository.findAll(
                companyId, establishmentId, query
        );
    }

    public EmissionPoint findById(UUID companyId, UUID id) {
        return repository.findById(companyId, id);
    }

    public EmissionPoint create(
            UUID companyId,
            String username,
            EmissionPointData data
    ) {
        return repository.create(companyId, username, data);
    }

    public EmissionPoint update(
            UUID companyId,
            UUID id,
            String username,
            EmissionPointData data
    ) {
        return repository.update(
                companyId, id, username, data
        );
    }

    public EmissionPoint changeStatus(
            UUID companyId,
            UUID id,
            String username,
            boolean isActive
    ) {
        return repository.changeStatus(
                companyId, id, username, isActive
        );
    }

    public void delete(
            UUID companyId,
            UUID id,
            String username
    ) {
        repository.delete(companyId, id, username);
    }
}
