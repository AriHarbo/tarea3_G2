package com.example.menu.shared.web;

/** Names used to carry the trace id of a request: the HTTP header and the logging context (MDC) keys. */
public final class TraceContext {

    public static final String HEADER = "Trace-ID";
    public static final String TRACE_ID_KEY = "traceId";
    public static final String TENANT_KEY = "tenant";

    private TraceContext() {}
}
