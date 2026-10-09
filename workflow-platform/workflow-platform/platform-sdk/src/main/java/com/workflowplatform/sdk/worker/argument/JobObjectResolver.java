package com.workflowplatform.sdk.worker.argument;

import com.workflowplatform.sdk.api.model.Job;
import java.lang.reflect.Parameter;

/** Xử lý parameter có type Job — inject job gốc. */
public final class JobObjectResolver implements ArgumentResolver {

  @Override
  public boolean supports(Parameter parameter) {
    return Job.class.equals(parameter.getType());
  }

  @Override
  public Object resolve(Parameter parameter, Job job) {
    return job;
  }
}
