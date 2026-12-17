
package com.example.menu.shared.error;

/** Represents a master data business error. */
public final class MasterException extends RuntimeException
        implements CodedException {

    private final ErrorCode errorCode;

    public MasterException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    @Override
    public ErrorCode errorCode() {
        return errorCode;
    }
}
