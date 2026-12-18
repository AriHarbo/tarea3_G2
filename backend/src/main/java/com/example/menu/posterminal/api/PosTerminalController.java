
package com.example.menu.posterminal.api;

import com.example.menu.identity.domain.AuthenticatedUser;
import com.example.menu.posterminal.application.ListPosTerminalsUseCase;
import com.example.menu.posterminal.application.ManagePosTerminalsUseCase;
import com.example.menu.posterminal.domain.PosTerminal;
import com.example.menu.shared.api.StatusRequest;
import com.example.menu.shared.domain.PageQuery;
import com.example.menu.shared.domain.PageResult;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/**
 - POS terminal endpoints: list, detail, create, edit, status change and logical delete.
 The company always comes from the token, never from the request.
 */
@RestController
@RequestMapping("/api/v1/pos-terminals")
public class PosTerminalController {

    private final ListPosTerminalsUseCase listPosTerminals;
    private final ManagePosTerminalsUseCase managePosTerminals;

    public PosTerminalController(
            ListPosTerminalsUseCase listPosTerminals,
            ManagePosTerminalsUseCase managePosTerminals
    ) {
        this.listPosTerminals = listPosTerminals;
        this.managePosTerminals = managePosTerminals;
    }

    @GetMapping
    public PageResult<PosTerminal> list(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "code") String sortBy,
            @RequestParam(defaultValue = "ASC") String direction
    ) {
        PageQuery query = new PageQuery(
                page,
                size,
                search,
                status,
                sortBy,
                direction
        );

        return listPosTerminals.execute(
                user.companyId(),
                query
        );
    }

    @GetMapping("/{id}")
    public PosTerminal findById(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id
    ) {
        return managePosTerminals.findById(
                user.companyId(),
                id
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PosTerminal create(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestBody PosTerminalRequest request
    ) {
        return managePosTerminals.create(
                user.companyId(),
                user.username(),
                request.toDomain()
        );
    }

    @PutMapping("/{id}")
    public PosTerminal update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestBody PosTerminalRequest request
    ) {
        return managePosTerminals.update(
                user.companyId(),
                id,
                user.username(),
                request.toDomain()
        );
    }

    @PatchMapping("/{id}/status")
    public PosTerminal changeStatus(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestBody StatusRequest request
    ) {
        return managePosTerminals.changeStatus(
                user.companyId(),
                id,
                user.username(),
                request.activeValue()
        );
    }

    @DeleteMapping("/{id}")
    public Map<String, Boolean> delete(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id
    ) {
        managePosTerminals.delete(
                user.companyId(),
                id,
                user.username()
        );

        return Map.of("deleted", true);
    }
}
