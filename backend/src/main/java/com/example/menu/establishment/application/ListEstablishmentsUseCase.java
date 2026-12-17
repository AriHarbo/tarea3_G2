
package com.example.menu.establishment.application;

import com.example.menu.establishment.domain.Establishment;
import com.example.menu.establishment.domain.EstablishmentRepository;
import com.example.menu.shared.domain.PageQuery;
import com.example.menu.shared.domain.PageResult;

import java.util.UUID;

/** Lists establishments belonging to the authenticated company. */
public final class ListEstablishmentsUseCase {

    private final EstablishmentRepository repository;

    public ListEstablishmentsUseCase(
            EstablishmentRepository repository
    ) {
        this.repository = repository;
    }

    public PageResult<Establishment> execute(
            UUID companyId,
            PageQuery query
    ) {
        return repository.findAll(companyId, query);
    }
}
