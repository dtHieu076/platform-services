package com.workflowplatform.core.topic.application.port.in;

import com.workflowplatform.core.topic.application.query.ListTopicsQuery;
import com.workflowplatform.core.topic.application.view.TopicPageView;

public interface ListTopicsUseCase {
    TopicPageView execute(ListTopicsQuery query);
}
