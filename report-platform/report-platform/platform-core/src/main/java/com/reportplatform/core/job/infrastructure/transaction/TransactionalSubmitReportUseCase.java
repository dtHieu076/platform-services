package com.reportplatform.core.job.infrastructure.transaction;

import com.reportplatform.core.job.application.command.SubmitReportCommand;
import com.reportplatform.core.job.application.port.in.SubmitReportUseCase;
import com.reportplatform.core.job.application.view.SubmitResultView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalSubmitReportUseCase implements SubmitReportUseCase {
    private final SubmitReportUseCase delegate;
    public TransactionalSubmitReportUseCase(SubmitReportUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public SubmitResultView execute(SubmitReportCommand c) { return delegate.execute(c); }
}
