package com.example.menu.shared.error;

/** A business validation failed, for example a second main establishment. */
public class BusinessRuleException extends RuntimeException implements CodedException {

    public BusinessRuleException(String message) {
        super(message);
    }

    @Override
    public ErrorCode errorCode() {
        return ErrorCode.UNPROCESSABLE_ENTITY;
    }
}
