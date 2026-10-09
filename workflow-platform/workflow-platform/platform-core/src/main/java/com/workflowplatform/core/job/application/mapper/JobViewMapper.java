package com.workflowplatform.core.job.application.mapper;

import com.workflowplatform.core.job.application.view.JobListItemView;
import com.workflowplatform.core.job.application.view.JobLookupView;
import org.springframework.stereotype.Component;

@Component
public final class JobViewMapper {
  public JobLookupView toLookup(JobListItemView item) {
    return new JobLookupView(
        item.id(),
        item.zeebeJobKey(),
        item.topicName(),
        item.processInstanceId(),
        item.status(),
        item.elementId(),
        item.elementName());
  }
}
