package com.example.menu.documentsequences;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for adjusting the next_value of a document sequence.
 */
public record AdjustDocumentSequenceRequest(
        @NotNull(message = "El nuevo siguiente número es obligatorio")
        @Min(value = 1, message = "El siguiente número debe ser mayor o igual a 1")
        Long nextValue
) {}