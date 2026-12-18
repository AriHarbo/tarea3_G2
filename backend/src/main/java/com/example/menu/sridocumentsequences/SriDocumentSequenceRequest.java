package com.example.menu.sridocumentsequences;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for creating or updating an SRI document sequence.
 */
public record SriDocumentSequenceRequest(
        @NotNull(message = "El punto de emisión es obligatorio")
        UUID emissionPointId,

        @NotNull(message = "El tipo de comprobante SRI es obligatorio")
        Long sriDocumentTypeId,

        @NotNull(message = "El secuencial actual es obligatorio")
        @Min(value = 0, message = "El secuencial debe ser mayor o igual a 0")
        @Max(value = 999_999_999, message = "El secuencial no puede superar 999999999")
        Long currentSequence
) {}