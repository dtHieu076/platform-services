package com.workflowplatform.sdk.worker.argument;

import com.workflowplatform.sdk.api.model.Job;
import java.lang.reflect.Parameter;

/** Interface cho resolver. Có supports(Parameter) và resolve(Parameter, Job). */
public interface ArgumentResolver {

  boolean supports(Parameter parameter);

  Object resolve(Parameter parameter, Job job);
}
