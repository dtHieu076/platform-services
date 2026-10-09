package com.workflowplatform.sdk.spring.worker;

import com.workflowplatform.sdk.annotation.JobWorker;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.util.ReflectionUtils;

/**
 * Spring hook — được gọi sau khi mỗi bean được khởi tạo nhưng trước khi vào sử dụng. Nhiệm vụ: quét
 * tất cả method trong bean, tìm @JobWorker, đăng ký vào registry.
 */
public final class JobWorkerBeanPostProcessor implements BeanPostProcessor {

  private final JobWorkerRegistry registry;

  public JobWorkerBeanPostProcessor(JobWorkerRegistry registry) {
    this.registry = registry;
  }

  @Override
  public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {

    Class<?> targetClass = org.springframework.aop.support.AopUtils.getTargetClass(bean);
    ReflectionUtils.doWithMethods(
        targetClass,
        method -> {
          JobWorker annotation = AnnotationUtils.findAnnotation(method, JobWorker.class);
          if (annotation == null) {
            return;
          }
          if (!java.lang.reflect.Modifier.isPublic(method.getModifiers())) {
            throw new IllegalStateException(
                "@JobWorker method "
                    + targetClass.getSimpleName()
                    + "."
                    + method.getName()
                    + " must be public. "
                    + "Private/protected methods are not permitted "
                    + "because they cannot be invoked reflectively "
                    + "through Spring's proxy chain.");
          }
          registry.register(new JobWorkerMethodMetadata(bean, method, annotation));
        });

    return bean;
  }
}
