package com.workflowplatform.core.platform.observability.logging.context;

import com.workflowplatform.core.shared.context.CorrelationContextPort;
import java.util.Optional;

public final class MdcCorrelationContextAdapter implements CorrelationContextPort {
    @Override
    public Optional<String> findCorrelationId() {
        return Optional.ofNullable(CorrelationIdContext.get());
    }
}
