package com.workflowplatform.sdk.worker.argument;

import com.workflowplatform.sdk.api.Job;

import java.lang.reflect.Parameter;

/**
 * Resolves any parameter whose declared type is {@link Job} by returning
 * the currently-dispatched Job. No annotation required — this mirrors
 * how Spring MVC auto-injects {@code HttpServletRequest}.
 *
 * <p>
 * Registered first in {@link ArgumentResolverRegistry} so that a
 * declared {@code Job} parameter always resolves to the framework
 * value even if the developer accidentally puts a {@code @Variable} on
 * it (which would then be a signature error, correctly caught).
 */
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
