package com.workflowplatform.sdk.worker.argument;

import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.worker.context.JobContext;
import java.lang.reflect.Parameter;

public final class JobContextResolver implements ArgumentResolver {

  @Override
  public boolean supports(Parameter parameter) {
    return JobContext.class.equals(parameter.getType());
  }

  @Override
  public Object resolve(Parameter parameter, Job job) {
    return JobContext.current()
        .orElseThrow(
            () ->
                new IllegalStateException(
                    "JobContext not available — parameter injection requires the dispatcher "
                        + "to bind the context before invoking the handler"));
  }
}
