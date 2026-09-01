package com.workflowplatform.core.platform.observability.logging.context;

import org.slf4j.MDC;

public final class CorrelationIdContext {
    public static final String HEADER_NAME = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";
    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private CorrelationIdContext() {
    }

    public static void set(String correlationId) {
        if (correlationId == null || correlationId.isBlank()) {
            throw new IllegalArgumentException("CORRELATION_ID_REQUIRED");
        }
        String normalized = correlationId.trim();
        CURRENT.set(normalized);
        MDC.put(MDC_KEY, normalized);
    }

    public static String get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
        MDC.remove(MDC_KEY);
    }
}
