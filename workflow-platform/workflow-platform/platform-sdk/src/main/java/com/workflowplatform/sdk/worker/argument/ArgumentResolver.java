package com.workflowplatform.sdk.worker.argument;

import com.workflowplatform.sdk.api.Job;

import java.lang.reflect.Parameter;

/**
 * Strategy contract for resolving one handler-method parameter into the
 * value the framework will pass at invocation time (US-061, US-062).
 *
 * <p>
 * Implementations live in {@code worker.argument} — each covers a
 * distinct annotation or type:
 * <ul>
 * <li>{@link JobObjectResolver} — auto-injects the {@link Job} itself
 * when the parameter type is {@code Job};</li>
 * <li>{@link VariableResolver} — handles
 * {@code @Variable("key") T param};</li>
 * <li>{@link VariablesResolver} — handles
 * {@code @Variables POJO param}.</li>
 * </ul>
 *
 * <p>
 * Resolvers are consulted in registration order via
 * {@link ArgumentResolverRegistry}; the first one whose
 * {@link #supports(Parameter)} returns true wins.
 */
public interface ArgumentResolver {

    /**
     * Returns true when this resolver knows how to produce a value for
     * the given parameter. Callable at method-registration time so the
     * framework can validate the entire handler signature up front —
     * a parameter with no matching resolver is a startup error.
     */
    boolean supports(Parameter parameter);

    /**
     * Produces the value to pass for {@code parameter} when the given
     * {@code job} is being dispatched.
     *
     * @throws com.workflowplatform.sdk.api.exception.HandlerMappingException
     *                                                                    when the
     *                                                                    value
     *                                                                    cannot be
     *                                                                    produced
     *                                                                    (missing
     *                                                                    variable,
     *                                                                    wrong
     *                                                                    type, ...)
     */
    Object resolve(Parameter parameter, Job job);
}