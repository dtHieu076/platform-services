package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.port.in.CheckServiceAvailabilityUseCase;
import com.workflowplatform.core.integration.application.query.CheckServiceAvailabilityQuery;
import com.workflowplatform.core.integration.application.view.ServiceAvailabilityView;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalCheckServiceAvailabilityUseCase implements CheckServiceAvailabilityUseCase {

    private final CheckServiceAvailabilityUseCase delegate;

    public TransactionalCheckServiceAvailabilityUseCase(CheckServiceAvailabilityUseCase delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceAvailabilityView execute(CheckServiceAvailabilityQuery query) {
        return delegate.execute(query);
    }
}