package com.reportplatform.core.job.infrastructure.transaction;

import com.reportplatform.core.job.application.command.DiscardDeadLetterCommand;
import com.reportplatform.core.job.application.command.RequeueDeadLetterCommand;
import com.reportplatform.core.job.application.port.in.ManageDeadLetterUseCase;
import com.reportplatform.core.job.application.query.ListDeadLettersQuery;
import com.reportplatform.core.job.application.view.DeadLetterView;
import com.reportplatform.core.job.application.view.PageView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalManageDeadLetterUseCase implements ManageDeadLetterUseCase {
    private final ManageDeadLetterUseCase delegate;
    public TransactionalManageDeadLetterUseCase(ManageDeadLetterUseCase d) { this.delegate = Objects.requireNonNull(d); }

    @Override @Transactional
    public DeadLetterView requeue(RequeueDeadLetterCommand c) { return delegate.requeue(c); }

    @Override @Transactional
    public void discard(DiscardDeadLetterCommand c) { delegate.discard(c); }

    @Override
    public PageView<DeadLetterView> list(ListDeadLettersQuery q) { return delegate.list(q); }
}
