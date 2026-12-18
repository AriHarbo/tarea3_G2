package com.example.menu.sridocumentsequences;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for adjusting the current sequence value.
 */
public record AdjustSriSequenceRequest(
        @NotNull(message = "El nuevo secuencial es obligatorio")
        @Min(value = 0, message = "El secuencial debe ser mayor o igual a 0")
        @Max(value = 999_999_999, message = "El secuencial no puede superar 999999999")
        Long currentSequence
) {}