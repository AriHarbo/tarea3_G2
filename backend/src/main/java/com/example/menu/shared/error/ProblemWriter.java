package com.example.menu.shared.error;

import com.example.menu.shared.web.TraceContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Writes the error body straight to the response, for code that runs before Spring MVC and cannot use the
 * exception handler (servlet filters). The JSON is assembled by hand and every value is escaped.
 */
public final class ProblemWriter {

    public static final String CONTENT_TYPE = "application/problem+json";

    private ProblemWriter() {}

    public static void write(HttpServletRequest request, HttpServletResponse response, ErrorCode code, String detail)
            throws IOException {
        write(request, response, code, detail, Map.of());
    }

    public static void write(
            HttpServletRequest request,
            HttpServletResponse response,
            ErrorCode code,
            String detail,
            Map<String, Object> extraProperties) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        StringBuilder json = new StringBuilder(256);
        json.append("{\"type\":\"about:blank\"");
        field(json, "title", code.title());
        json.append(",\"status\":").append(code.status());
        field(json, "detail", detail);
        field(json, "instance", request.getRequestURI());
        field(json, Problems.CODE, code.name());
        field(json, Problems.TRACE_ID, MDC.get(TraceContext.TRACE_ID_KEY));
        if (extraProperties != null) {
            for (Map.Entry<String, Object> entry : extraProperties.entrySet()) {
                appendProperty(json, entry.getKey(), entry.getValue());
            }
        }
        json.append('}');

        response.resetBuffer();
        response.setStatus(code.status());
        response.setContentType(CONTENT_TYPE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getOutputStream().write(json.toString().getBytes(StandardCharsets.UTF_8));
        response.flushBuffer();
    }

    private static void appendProperty(StringBuilder json, String name, Object value) {
        if (name == null || value == null) {
            return;
        }
        if (value instanceof Number || value instanceof Boolean) {
            json.append(",\"").append(escape(name)).append("\":").append(value);
        } else {
            field(json, escape(name), value.toString());
        }
    }

    private static void field(StringBuilder json, String name, String value) {
        if (value == null) {
            return;
        }
        json.append(",\"").append(name).append("\":\"").append(escape(value)).append('"');
    }

    private static String escape(String value) {
        StringBuilder escaped = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (c < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) c));
                    } else {
                        escaped.append(c);
                    }
                }
            }
        }
        return escaped.toString();
    }
}
