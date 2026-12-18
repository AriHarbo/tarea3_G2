
package com.example.menu.posterminal.domain;

import com.example.menu.shared.domain.PageQuery;
import com.example.menu.shared.domain.PageResult;

import java.util.UUID;

/**
 - Persistence operations for POS terminals.
 */
public interface PosTerminalRepository {

    PageResult<PosTerminal> findAll(
            UUID companyId,
            PageQuery query
    );

    PosTerminal findById(UUID companyId, UUID id);

    PosTerminal create(
            UUID companyId,
            String username,
            PosTerminalData data
    );

    PosTerminal update(
            UUID companyId,
            UUID id,
            String username,
            PosTerminalData data
    );

    PosTerminal changeStatus(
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
