package com.workflowplatform.core.jobgateway.application.mapper;

import com.workflowplatform.core.jobgateway.application.view.ActivatedJobView;
import com.workflowplatform.core.jobgateway.domain.model.ActivatedJob;

public final class ActivatedJobViewMapper {
    public ActivatedJobView toView(ActivatedJob job) {
        return new ActivatedJobView(
                job.jobKey().value(),
                job.topicName().value(),
                job.processInstanceId(),
                job.processKey(),
                job.elementId(),
                job.elementName(),
                job.variables(),
                job.deadline(),
                job.retryCount());
    }
}
