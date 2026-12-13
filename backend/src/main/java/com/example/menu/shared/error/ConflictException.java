package com.example.menu.shared.error;

/** A record already exists or violates a uniqueness rule. */
public class ConflictException extends RuntimeException implements CodedException {

    public ConflictException(String message) {
        super(message);
    }

    @Override
    public ErrorCode errorCode() {
        return ErrorCode.CONFLICT;
    }
}
