package com.reportplatform.core.job.infrastructure.transaction;

import com.reportplatform.core.job.application.command.CancelJobCommand;
import com.reportplatform.core.job.application.port.in.CancelJobUseCase;
import com.reportplatform.core.job.application.view.JobStatusView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalCancelJobUseCase implements CancelJobUseCase {
    private final CancelJobUseCase delegate;
    public TransactionalCancelJobUseCase(CancelJobUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public JobStatusView execute(CancelJobCommand c) { return delegate.execute(c); }
}
