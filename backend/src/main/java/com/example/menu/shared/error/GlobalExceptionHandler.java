package com.example.menu.shared.error;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The single error handler of the API: every controller failure leaves as {@code application/problem+json}
 * with a stable {@code code} (see {@link ErrorCode}) and the {@code traceId}.
 *
 * <ul>
 *   <li>Exceptions that implement {@link CodedException} say their own code.
 *   <li>{@link IllegalArgumentException} rejects bad input: {@code VALIDATION_FAILED}.
 *   <li>Bean-validation and framework errors get a code too; validation failures list
 *       {@code errors: {field: [messages]}}.
 *   <li>Anything else is a 500 with a fixed message: the exception text never reaches the caller, it is logged.
 * </ul>
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleAny(Exception e, WebRequest request) {
        ProblemDetail problem;
        if (e instanceof CodedException coded) {
            problem = Problems.of(coded.errorCode(), e.getMessage());
            coded.problemProperties().forEach(problem::setProperty);
        } else if (e instanceof IllegalArgumentException) {
            problem = Problems.of(ErrorCode.VALIDATION_FAILED, e.getMessage());
        } else {
            log.error("Unhandled exception", e);
            problem = Problems.of(ErrorCode.INTERNAL_ERROR, "An unexpected error occurred");
        }
        return handleExceptionInternal(e, problem, new HttpHeaders(), HttpStatusCode.valueOf(problem.getStatus()), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Object> handleDataIntegrity(DataIntegrityViolationException e, WebRequest request) {
        ProblemDetail problem = Problems.of(
                ErrorCode.CONFLICT,
                "The record violates a uniqueness or reference rule");
        return handleExceptionInternal(
                e, problem, new HttpHeaders(), HttpStatusCode.valueOf(409), request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = Problems.of(ErrorCode.VALIDATION_FAILED, "Request validation failed");
        problem.setProperty("errors", fieldErrors(ex));
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /** {@code {field: [messages]}}, in the order the errors were found; errors of no field use the object name. */
    private static Map<String, List<String>> fieldErrors(MethodArgumentNotValidException ex) {
        Map<String, List<String>> errors = new LinkedHashMap<>();
        for (ObjectError error : ex.getBindingResult().getAllErrors()) {
            String field = error instanceof FieldError f ? f.getField() : error.getObjectName();
            errors.computeIfAbsent(field, k -> new ArrayList<>()).add(String.valueOf(error.getDefaultMessage()));
        }
        return errors;
    }

    /** Framework errors arrive as problem details without a code: give them one from their status. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                            HttpStatusCode statusCode, WebRequest request) {
        ResponseEntity<Object> response = super.handleExceptionInternal(ex, body, headers, statusCode, request);
        if (response != null && response.getBody() instanceof ProblemDetail problem) {
            Problems.decorate(problem, codeFor(statusCode.value()));
        }
        return response;
    }

    static ErrorCode codeFor(int status) {
        return switch (status) {
            case 401 -> ErrorCode.UNAUTHORIZED;
            case 403 -> ErrorCode.FORBIDDEN;
            case 404 -> ErrorCode.NOT_FOUND;
            case 405 -> ErrorCode.METHOD_NOT_ALLOWED;
            case 409 -> ErrorCode.CONFLICT;
            case 415 -> ErrorCode.UNSUPPORTED_MEDIA_TYPE;
            case 422 -> ErrorCode.UNPROCESSABLE_ENTITY;
            case 429 -> ErrorCode.TOO_MANY_REQUESTS;
            default -> status >= 500 ? ErrorCode.INTERNAL_ERROR : ErrorCode.VALIDATION_FAILED;
        };
    }
}
