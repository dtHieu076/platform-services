package com.workflowplatform.sdk.spring.worker;

import com.workflowplatform.sdk.annotation.JobWorker;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Method;

/**
 * Spring {@link BeanPostProcessor} that scans every bean for
 * {@code @JobWorker}-annotated methods and registers them into the
 * {@link JobWorkerRegistry} (US-054).
 *
 * <p>
 * Runs during context bootstrap on {@link #postProcessAfterInitialization
 * postProcessAfterInitialization}, so the bean is fully populated by
 * the time we look at its methods.
 *
 * <p>
 * The scan is intentionally conservative:
 * <ul>
 * <li>public methods only — {@code @JobWorker} on a private method is
 * a signature error;</li>
 * <li>Spring-style annotation resolution ({@link AnnotationUtils}) so
 * meta-annotations (e.g. developer-created stereotypes) still
 * trigger registration.</li>
 * </ul>
 *
 * <p>
 * Signature validation itself lives in {@code HandlerMethodInvoker}
 * (Vòng 6 Phần 3); this processor only records "found one" and lets
 * the invoker fail-fast later when {@link JobWorkerLifecycle} builds
 * the workers.
 */
public final class JobWorkerBeanPostProcessor implements BeanPostProcessor {

    private final JobWorkerRegistry registry;

    public JobWorkerBeanPostProcessor(JobWorkerRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName)
            throws BeansException {

        // Iterate declared+inherited methods once. ReflectionUtils
        // handles CGLIB-proxied classes correctly.
        Class<?> targetClass = org.springframework.aop.support.AopUtils.getTargetClass(bean);
        ReflectionUtils.doWithMethods(targetClass, method -> {
            JobWorker annotation = AnnotationUtils.findAnnotation(method, JobWorker.class);
            if (annotation == null) {
                return;
            }
            if (!java.lang.reflect.Modifier.isPublic(method.getModifiers())) {
                throw new IllegalStateException(
                        "@JobWorker method " + targetClass.getSimpleName()
                                + "." + method.getName() + " must be public. "
                                + "Private/protected methods are not permitted "
                                + "because they cannot be invoked reflectively "
                                + "through Spring's proxy chain.");
            }
            registry.register(new JobWorkerMethodMetadata(bean, method, annotation));
        });

        return bean;
    }
}