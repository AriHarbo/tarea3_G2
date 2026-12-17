
package com.example.menu.identity.domain;

import com.example.menu.shared.error.CodedException;
import com.example.menu.shared.error.ErrorCode;

/** Raised when an access token cannot be accepted. */
public final class TokenValidationException
        extends RuntimeException implements CodedException {

    private final ErrorCode code;

    public TokenValidationException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    @Override
    public ErrorCode errorCode() {
        return code;
    }
}
