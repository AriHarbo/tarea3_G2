package com.example.menu.shared.error;

/**
 * Stable, machine-readable error codes of the API. Clients decide by {@link #name()}, never by the English detail.
 * A published code is never renamed or reused for another meaning: new situations get new codes.
 */
public enum ErrorCode {

    VALIDATION_FAILED(400, "Validation failed"),
    UNAUTHORIZED(401, "Authentication required"),
    TOKEN_EXPIRED(401, "Token expired"),
    FORBIDDEN(403, "Access denied"),
    NOT_FOUND(404, "Not found"),
    METHOD_NOT_ALLOWED(405, "Method not allowed"),
    CONFLICT(409, "Conflict"),
    UNSUPPORTED_MEDIA_TYPE(415, "Unsupported media type"),
    UNPROCESSABLE_ENTITY(422, "Business rule violation"),
    ACCOUNT_LOCKED(423, "Account locked"),
    TOO_MANY_REQUESTS(429, "Too many requests"),
    INTERNAL_ERROR(500, "Internal error");

    private final int status;
    private final String title;

    ErrorCode(int status, String title) {
        this.status = status;
        this.title = title;
    }

    public int status() { return status; }

    public String title() { return title; }
}
