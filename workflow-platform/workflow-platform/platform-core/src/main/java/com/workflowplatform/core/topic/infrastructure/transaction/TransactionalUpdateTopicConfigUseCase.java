package com.workflowplatform.core.topic.infrastructure.transaction;

import com.workflowplatform.core.topic.application.command.UpdateTopicConfigCommand;
import com.workflowplatform.core.topic.application.port.in.UpdateTopicConfigUseCase;
import com.workflowplatform.core.topic.application.view.TopicDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalUpdateTopicConfigUseCase implements UpdateTopicConfigUseCase {
    private final UpdateTopicConfigUseCase delegate;
    public TransactionalUpdateTopicConfigUseCase(UpdateTopicConfigUseCase delegate) { this.delegate = delegate; }
    @Override
    @Transactional
    public TopicDetailView execute(UpdateTopicConfigCommand command) { return delegate.execute(command); }
}
