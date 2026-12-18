package com.example.menu.documentsequences;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request payload for creating or updating an internal document sequence.
 */
public record DocumentSequenceRequest(
        @NotBlank(message = "El tipo de documento es obligatorio")
        @Size(max = 40, message = "El tipo de documento no puede superar 40 caracteres")
        String documentType,

        // Optional: null means company-wide sequence
        UUID establishmentId,

        @Size(max = 7, message = "La clave de período no puede superar 7 caracteres")
        String periodKey,

        @NotBlank(message = "El prefijo es obligatorio")
        @Size(max = 10, message = "El prefijo no puede superar 10 caracteres")
        String prefix,

        @NotNull(message = "El relleno de ceros es obligatorio")
        @Min(value = 1, message = "El relleno de ceros debe ser al menos 1")
        @Max(value = 18, message = "El relleno de ceros no puede superar 18")
        Short padding,

        @NotBlank(message = "La política de reinicio es obligatoria")
        @Pattern(regexp = "NEVER|YEARLY|MONTHLY", message = "La política de reinicio debe ser NEVER, YEARLY o MONTHLY")
        String resetPolicy,

        @NotNull(message = "El siguiente número es obligatorio")
        @Min(value = 1, message = "El siguiente número debe ser mayor o igual a 1")
        Long nextValue,

        Boolean isActive
) {}