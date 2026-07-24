package com.reportplatform.core.job.infrastructure.transaction;

import com.reportplatform.core.job.application.command.ProcessJobCommand;
import com.reportplatform.core.job.application.port.in.ProcessJobUseCase;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalProcessJobUseCase implements ProcessJobUseCase {
    private final ProcessJobUseCase delegate;
    public TransactionalProcessJobUseCase(ProcessJobUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public void execute(ProcessJobCommand c) { delegate.execute(c); }
}
