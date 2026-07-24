package com.reportplatform.core.job.infrastructure.transaction;

import com.reportplatform.core.job.application.command.RetryJobCommand;
import com.reportplatform.core.job.application.port.in.RetryJobUseCase;
import com.reportplatform.core.job.application.view.JobStatusView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalRetryJobUseCase implements RetryJobUseCase {
    private final RetryJobUseCase delegate;
    public TransactionalRetryJobUseCase(RetryJobUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public JobStatusView execute(RetryJobCommand c) { return delegate.execute(c); }
}
