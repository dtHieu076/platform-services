package com.workflowplatform.core.topic.application.port.in;

import com.workflowplatform.core.topic.application.query.LookupTopicsQuery;
import com.workflowplatform.core.topic.application.view.TopicLookupView;
import java.util.List;

public interface LookupTopicsUseCase {
    List<TopicLookupView> execute(LookupTopicsQuery query);
}
