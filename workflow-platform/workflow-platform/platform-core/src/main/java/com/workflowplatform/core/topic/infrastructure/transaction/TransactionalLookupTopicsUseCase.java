package com.workflowplatform.core.topic.infrastructure.transaction;

import com.workflowplatform.core.topic.application.port.in.LookupTopicsUseCase;
import com.workflowplatform.core.topic.application.query.LookupTopicsQuery;
import com.workflowplatform.core.topic.application.view.TopicLookupView;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalLookupTopicsUseCase implements LookupTopicsUseCase {
    private final LookupTopicsUseCase delegate;
    public TransactionalLookupTopicsUseCase(LookupTopicsUseCase delegate) { this.delegate = delegate; }
    @Override
    @Transactional(readOnly = true)
    public List<TopicLookupView> execute(LookupTopicsQuery query) { return delegate.execute(query); }
}
