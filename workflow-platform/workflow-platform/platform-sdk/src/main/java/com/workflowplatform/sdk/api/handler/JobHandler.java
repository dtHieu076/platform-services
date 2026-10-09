package com.workflowplatform.sdk.api.handler;

import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.result.JobResult;

@FunctionalInterface
public interface JobHandler {
  JobResult handle(Job job);
}
