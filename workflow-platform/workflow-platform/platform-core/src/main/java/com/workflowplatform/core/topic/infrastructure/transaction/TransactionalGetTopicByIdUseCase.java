package com.workflowplatform.core.topic.infrastructure.transaction;

import com.workflowplatform.core.topic.application.port.in.GetTopicByIdUseCase;
import com.workflowplatform.core.topic.application.query.GetTopicByIdQuery;
import com.workflowplatform.core.topic.application.view.TopicDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalGetTopicByIdUseCase implements GetTopicByIdUseCase {
    private final GetTopicByIdUseCase delegate;
    public TransactionalGetTopicByIdUseCase(GetTopicByIdUseCase delegate) { this.delegate = delegate; }
    @Override
    @Transactional(readOnly = true)
    public TopicDetailView execute(GetTopicByIdQuery query) { return delegate.execute(query); }
}
