
package com.example.menu.posterminal.application;

import com.example.menu.posterminal.domain.PosTerminal;
import com.example.menu.posterminal.domain.PosTerminalRepository;
import com.example.menu.shared.domain.PageQuery;
import com.example.menu.shared.domain.PageResult;

import java.util.UUID;

/**
 - Lists POS terminals of one company with server-side paging and filters.
 */
public final class ListPosTerminalsUseCase {

    private final PosTerminalRepository repository;

    public ListPosTerminalsUseCase(
            PosTerminalRepository repository
    ) {
        this.repository = repository;
    }

    public PageResult<PosTerminal> execute(
            UUID companyId,
            PageQuery query
    ) {
        return repository.findAll(companyId, query);
    }
}
