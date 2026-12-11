package com.example.menu.shared.error;

import com.example.menu.shared.web.TraceContext;
import org.slf4j.MDC;
import org.springframework.http.ProblemDetail;

/** Builds the error body of the API: problem details plus {@code code} and {@code traceId}. */
public final class Problems {

    public static final String CODE = "code";
    public static final String TRACE_ID = "traceId";

    private Problems() {}

    public static ProblemDetail of(ErrorCode code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatus(code.status());
        problem.setTitle(code.title());
        if (detail != null) {
            problem.setDetail(detail);
        }
        return decorate(problem, code);
    }

    /** Adds {@code code} (unless already set) and the current {@code traceId} to a problem. */
    static ProblemDetail decorate(ProblemDetail problem, ErrorCode code) {
        if (problem.getProperties() == null || !problem.getProperties().containsKey(CODE)) {
            problem.setProperty(CODE, code.name());
        }
        String traceId = MDC.get(TraceContext.TRACE_ID_KEY);
        if (traceId != null) {
            problem.setProperty(TRACE_ID, traceId);
        }
        return problem;
    }
}
