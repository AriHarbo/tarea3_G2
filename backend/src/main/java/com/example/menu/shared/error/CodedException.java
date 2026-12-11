package com.example.menu.shared.error;

import java.util.Map;

/**
 * Implemented by the exceptions raised on purpose: it says which {@link ErrorCode} the failure is answered with.
 * The exception message becomes the English {@code detail}, so it must be safe to show to the caller.
 */
public interface CodedException {

    ErrorCode errorCode();

    /** Extra members for the problem body; none by default. */
    default Map<String, Object> problemProperties() {
        return Map.of();
    }
}
