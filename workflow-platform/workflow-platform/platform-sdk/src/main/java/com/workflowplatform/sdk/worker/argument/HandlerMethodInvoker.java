package com.workflowplatform.sdk.worker.argument;

import com.workflowplatform.sdk.annotation.Variables;
import com.workflowplatform.sdk.api.Job;
import com.workflowplatform.sdk.api.JobHandler;
import com.workflowplatform.sdk.api.JobResult;
import com.workflowplatform.sdk.api.exception.HandlerMappingException;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.Objects;

/**
 * Adapts a reflection-based handler method (annotated with
 * {@code @JobWorker}) into the framework's {@link JobHandler} functional
 * interface (US-054).
 *
 * <p>
 * At construction time the invoker:
 * <ol>
 * <li>validates the method signature (return type, parameter counts,
 * resolver availability);</li>
 * <li>pre-computes the resolver for each parameter so runtime
 * dispatch does not repeat the reflection lookup.</li>
 * </ol>
 *
 * <p>
 * At invocation time it:
 * <ol>
 * <li>resolves every parameter — a failure here throws
 * {@link HandlerMappingException} <b>before</b> the target method
 * is called (BR-039 fail-fast);</li>
 * <li>invokes the target method reflectively;</li>
 * <li>unwraps {@link InvocationTargetException} so the underlying
 * exception surfaces to the {@link JobDispatcher} unchanged.</li>
 * </ol>
 */
public final class HandlerMethodInvoker implements JobHandler {

    private final Object bean;
    private final Method method;
    private final ArgumentResolver[] resolvers;
    private final Parameter[] parameters;

    /**
     * Builds an invoker.
     *
     * @param bean     the object on which to call {@code method}; usually a
     *                 Spring bean but any instance works
     * @param method   the annotated handler method; must be public and
     *                 return {@code JobResult}
     * @param registry resolver chain to consult per parameter
     * @throws IllegalArgumentException if the method signature is invalid
     */
    public HandlerMethodInvoker(Object bean, Method method,
            ArgumentResolverRegistry registry) {
        this.bean = Objects.requireNonNull(bean, "bean must not be null");
        this.method = Objects.requireNonNull(method, "method must not be null");
        Objects.requireNonNull(registry, "registry must not be null");
        validateReturnType();
        this.parameters = method.getParameters();
        this.resolvers = resolveAll(registry);
        // Ensure private/protected @JobWorker methods still callable.
        method.setAccessible(true);
    }

    // -----------------------------------------------------------------
    // JobHandler entry point — this is what JobDispatcher calls
    // -----------------------------------------------------------------

    @Override
    public JobResult handle(Job job) {
        Object[] args = new Object[parameters.length];
        for (int i = 0; i < parameters.length; i++) {
            args[i] = resolvers[i].resolve(parameters[i], job);
        }
        try {
            return (JobResult) method.invoke(bean, args);
        } catch (IllegalAccessException iae) {
            throw new IllegalStateException(
                    "Unable to invoke handler " + qualifiedName()
                            + "; the method is inaccessible even after setAccessible(true)",
                    iae);
        } catch (InvocationTargetException ite) {
            // Unwrap so the JobDispatcher sees the developer's real
            // exception (BpmnErrorException, RuntimeException, ...).
            Throwable cause = ite.getCause();
            if (cause instanceof RuntimeException re) {
                throw re;
            }
            if (cause instanceof Error err) {
                throw err;
            }
            throw new IllegalStateException(
                    "Handler " + qualifiedName() + " threw a checked exception; "
                            + "handlers must declare only unchecked exceptions",
                    cause);
        }
    }

    // -----------------------------------------------------------------
    // Signature validation
    // -----------------------------------------------------------------

    private void validateReturnType() {
        if (!JobResult.class.isAssignableFrom(method.getReturnType())) {
            throw new IllegalArgumentException(
                    "Handler " + qualifiedName() + " must return JobResult (or a subtype); "
                            + "actual return type is " + method.getReturnType().getName());
        }
    }

    private ArgumentResolver[] resolveAll(ArgumentResolverRegistry registry) {
        Parameter[] params = method.getParameters();
        ArgumentResolver[] chain = new ArgumentResolver[params.length];
        int variablesCount = 0;

        for (int i = 0; i < params.length; i++) {
            Parameter p = params[i];
            ArgumentResolver r = registry.findResolver(p);
            if (r == null) {
                throw new IllegalArgumentException(
                        "Handler " + qualifiedName() + ", parameter #" + i
                                + " (" + p.getType().getSimpleName() + " " + p.getName()
                                + "): no ArgumentResolver supports it. "
                                + "Annotate it with @Variable / @Variables, "
                                + "or declare it as Job.");
            }
            chain[i] = r;
            if (p.isAnnotationPresent(Variables.class)) {
                variablesCount++;
            }
        }
        if (variablesCount > 1) {
            throw new IllegalArgumentException(
                    "Handler " + qualifiedName() + " declares "
                            + variablesCount + " @Variables parameters; at most one is allowed.");
        }
        return chain;
    }

    // -----------------------------------------------------------------
    // Getters — used by JobWorkerBuilder to fill in defaults
    // -----------------------------------------------------------------

    public Object getBean() {
        return bean;
    }

    public Method getMethod() {
        return method;
    }

    /** Returns the fully-qualified {@code ClassName.methodName} — for logging. */
    public String qualifiedName() {
        return method.getDeclaringClass().getSimpleName() + "." + method.getName();
    }

    // -----------------------------------------------------------------
    // Object
    // -----------------------------------------------------------------

    @Override
    public String toString() {
        return "HandlerMethodInvoker[" + qualifiedName()
                + ", params=" + Arrays.stream(parameters).map(Parameter::getType)
                        .map(Class::getSimpleName).toList()
                + "]";
    }
}