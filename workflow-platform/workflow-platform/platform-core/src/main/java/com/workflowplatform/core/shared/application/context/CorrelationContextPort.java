package com.workflowplatform.core.shared.application.context;

import java.util.Optional;

/** Technology-neutral access to the correlation identifier of the current execution. */
public interface CorrelationContextPort {
    Optional<String> findCorrelationId();

    default String correlationIdOr(String fallback) {
        return findCorrelationId().orElse(fallback);
    }
}
