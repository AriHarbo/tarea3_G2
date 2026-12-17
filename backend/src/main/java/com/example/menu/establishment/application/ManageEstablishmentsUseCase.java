
package com.example.menu.establishment.application;

import com.example.menu.establishment.domain.Establishment;
import com.example.menu.establishment.domain.EstablishmentData;
import com.example.menu.establishment.domain.EstablishmentRepository;

import java.util.UUID;

/** Manages establishment operations. */
public final class ManageEstablishmentsUseCase {

    private final EstablishmentRepository repository;

    public ManageEstablishmentsUseCase(
            EstablishmentRepository repository
    ) {
        this.repository = repository;
    }

    public Establishment findById(UUID companyId, UUID id) {
        return repository.findById(companyId, id);
    }

    public Establishment create(
            UUID companyId,
            String username,
            EstablishmentData data
    ) {
        return repository.create(companyId, username, data);
    }

    public Establishment update(
            UUID companyId,
            UUID id,
            String username,
            EstablishmentData data
    ) {
        return repository.update(companyId, id, username, data);
    }

    public Establishment changeStatus(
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
