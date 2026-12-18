
package com.example.menu.posterminal.application;

import com.example.menu.posterminal.domain.PosTerminal;
import com.example.menu.posterminal.domain.PosTerminalData;
import com.example.menu.posterminal.domain.PosTerminalRepository;

import java.util.UUID;

/**
 - Create, edit, change status and logically delete POS terminals.
 */
public final class ManagePosTerminalsUseCase {

    private final PosTerminalRepository repository;

    public ManagePosTerminalsUseCase(
            PosTerminalRepository repository
    ) {
        this.repository = repository;
    }

    public PosTerminal findById(UUID companyId, UUID id) {
        return repository.findById(companyId, id);
    }

    public PosTerminal create(
            UUID companyId,
            String username,
            PosTerminalData data
    ) {
        return repository.create(companyId, username, data);
    }

    public PosTerminal update(
            UUID companyId,
            UUID id,
            String username,
            PosTerminalData data
    ) {
        return repository.update(companyId, id, username, data);
    }

    public PosTerminal changeStatus(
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
