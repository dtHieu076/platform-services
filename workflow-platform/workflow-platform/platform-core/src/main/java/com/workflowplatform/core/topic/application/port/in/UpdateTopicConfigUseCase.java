package com.workflowplatform.core.topic.application.port.in;

import com.workflowplatform.core.topic.application.command.UpdateTopicConfigCommand;
import com.workflowplatform.core.topic.application.view.TopicDetailView;

public interface UpdateTopicConfigUseCase {
    TopicDetailView execute(UpdateTopicConfigCommand command);
}
