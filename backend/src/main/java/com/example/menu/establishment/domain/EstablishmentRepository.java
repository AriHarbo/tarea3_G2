
package com.example.menu.establishment.domain;

import com.example.menu.shared.domain.PageQuery;
import com.example.menu.shared.domain.PageResult;

import java.util.UUID;

/** Defines establishment persistence operations. */
public interface EstablishmentRepository {

    PageResult<Establishment> findAll(
            UUID companyId,
            PageQuery query
    );

    Establishment findById(
            UUID companyId,
            UUID id
    );

    Establishment create(
            UUID companyId,
            String username,
            EstablishmentData data
    );

    Establishment update(
            UUID companyId,
            UUID id,
            String username,
            EstablishmentData data
    );

    Establishment changeStatus(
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
