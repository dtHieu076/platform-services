package com.workflowplatform.core.topic.infrastructure.transaction;

import com.workflowplatform.core.topic.application.port.in.ListTopicsUseCase;
import com.workflowplatform.core.topic.application.query.ListTopicsQuery;
import com.workflowplatform.core.topic.application.view.TopicPageView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalListTopicsUseCase implements ListTopicsUseCase {
    private final ListTopicsUseCase delegate;
    public TransactionalListTopicsUseCase(ListTopicsUseCase delegate) { this.delegate = delegate; }
    @Override
    @Transactional(readOnly = true)
    public TopicPageView execute(ListTopicsQuery query) { return delegate.execute(query); }
}
