package com.workflowplatform.core.platform.transaction;

import java.util.Objects;
import java.util.function.Supplier;
import org.springframework.transaction.support.TransactionTemplate;

import com.workflowplatform.core.shared.application.port.out.UnitOfWorkPort;

/** Spring implementation of the shared unit-of-work contract. */
public final class SpringUnitOfWorkAdapter implements UnitOfWorkPort {
    private final TransactionTemplate transactionTemplate;

    public SpringUnitOfWorkAdapter(TransactionTemplate transactionTemplate) {
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate, "transactionTemplate");
    }

    @Override
    public <T> T execute(Supplier<T> work) {
        Supplier<T> requiredWork = UnitOfWorkPort.requireWork(work);
        return transactionTemplate.execute(status -> requiredWork.get());
    }

    @Override
    public void execute(Runnable work) {
        Runnable requiredWork = UnitOfWorkPort.requireWork(work);
        transactionTemplate.executeWithoutResult(status -> requiredWork.run());
    }
}
