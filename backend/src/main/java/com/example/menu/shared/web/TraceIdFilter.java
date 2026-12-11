package com.example.menu.shared.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Gives every request a trace id: the caller's {@code Trace-ID} header when it is a well-formed UUID, otherwise a
 * new one. The id goes into the logging context and into the response header (set before the chain runs, so it is
 * present on errors too). The incoming value is only trusted when it has the UUID shape, so free text cannot be
 * injected into log lines.
 */
public class TraceIdFilter extends OncePerRequestFilter {

    private static final Pattern UUID_SHAPE =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String traceId = resolve(request.getHeader(TraceContext.HEADER));
        MDC.put(TraceContext.TRACE_ID_KEY, traceId);
        response.setHeader(TraceContext.HEADER, traceId);
        try {
            chain.doFilter(request, response);
        } finally {
            // threads are pooled: nothing may leak into the next request
            MDC.remove(TraceContext.TRACE_ID_KEY);
            MDC.remove(TraceContext.TENANT_KEY);
        }
    }

    static String resolve(String incoming) {
        if (incoming != null && UUID_SHAPE.matcher(incoming.trim()).matches()) {
            return incoming.trim().toLowerCase();
        }
        return UUID.randomUUID().toString();
    }
}
