package com.workflowplatform.sdk.spring.worker;

import com.workflowplatform.sdk.annotation.JobWorker;

import java.lang.reflect.Method;
import java.util.Objects;

/**
 * Immutable descriptor of one {@code @JobWorker}-annotated method
 * discovered by {@link JobWorkerBeanPostProcessor} during Spring
 * context initialization (US-054).
 *
 * <p>
 * Held by {@link JobWorkerRegistry} until {@link JobWorkerLifecycle}
 * starts the actual workers.
 */
public final class JobWorkerMethodMetadata {

    private final Object bean;
    private final Method method;
    private final JobWorker annotation;

    public JobWorkerMethodMetadata(Object bean, Method method, JobWorker annotation) {
        this.bean = Objects.requireNonNull(bean, "bean must not be null");
        this.method = Objects.requireNonNull(method, "method must not be null");
        this.annotation = Objects.requireNonNull(annotation, "annotation must not be null");
    }

    public Object getBean() {
        return bean;
    }

    public Method getMethod() {
        return method;
    }

    public JobWorker getAnnotation() {
        return annotation;
    }

    /**
     * Returns {@code ClassName.methodName} for logging and error
     * messages.
     */
    public String qualifiedName() {
        return method.getDeclaringClass().getSimpleName() + "." + method.getName();
    }

    @Override
    public String toString() {
        return "JobWorkerMethodMetadata[" + qualifiedName()
                + ", topic=" + annotation.topic() + "]";
    }
}