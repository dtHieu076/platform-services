package com.workflowplatform.core.topic.application.port.in;

import com.workflowplatform.core.topic.application.query.GetTopicByIdQuery;
import com.workflowplatform.core.topic.application.view.TopicDetailView;

public interface GetTopicByIdUseCase {
    TopicDetailView execute(GetTopicByIdQuery query);
}
