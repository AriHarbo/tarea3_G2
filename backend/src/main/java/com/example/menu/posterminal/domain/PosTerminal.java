
package com.example.menu.posterminal.domain;

import java.util.UUID;

/**
 - POS terminal of a company, always linked to one emission point.
 */
public record PosTerminal(
        UUID id,
        UUID emissionPointId,
        String code,
        String name,
        PosTerminalStatus status
) {
}
