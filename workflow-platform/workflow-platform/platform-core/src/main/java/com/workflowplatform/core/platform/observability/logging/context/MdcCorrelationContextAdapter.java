package com.workflowplatform.core.platform.observability.logging.context;

import java.util.Optional;

import com.workflowplatform.core.shared.application.context.CorrelationContextPort;

public final class MdcCorrelationContextAdapter implements CorrelationContextPort {
    @Override
    public Optional<String> findCorrelationId() {
        return Optional.ofNullable(CorrelationIdContext.get());
    }
}
