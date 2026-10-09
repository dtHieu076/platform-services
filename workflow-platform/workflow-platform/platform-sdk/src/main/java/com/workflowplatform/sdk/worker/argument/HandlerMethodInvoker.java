package com.workflowplatform.sdk.worker.argument;

import com.workflowplatform.sdk.annotation.Variables;
import com.workflowplatform.sdk.api.handler.JobHandler;
import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.result.JobResult;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.Objects;

/**
 * Adapter từ method reflection sang {@link JobHandler}. Validate signature ngay lúc construct
 * (fail-fast) và pre-compute resolver cho từng parameter để runtime chỉ việc resolve args rồi
 * invoke. Khi invoke sẽ unwrap {@link InvocationTargetException} để lộ exception thật của
 * developer.
 */
public final class HandlerMethodInvoker implements JobHandler {

  private final Object bean;
  private final Method method;
  private final ArgumentResolver[] resolvers;
  private final Parameter[] parameters;

  /**
   * @param bean object chứa method, thường là Spring bean
   * @param method handler method đã được annotate; phải public và trả về {@code JobResult}
   * @param registry chain resolver để tra cho từng parameter
   * @throws IllegalArgumentException nếu signature của method không hợp lệ
   */
  public HandlerMethodInvoker(Object bean, Method method, ArgumentResolverRegistry registry) {
    this.bean = Objects.requireNonNull(bean, "bean must not be null");
    this.method = Objects.requireNonNull(method, "method must not be null");
    Objects.requireNonNull(registry, "registry must not be null");
    validateReturnType();
    this.parameters = method.getParameters();
    this.resolvers = resolveAll(registry);
    // Cho phép gọi cả method private/protected có @JobWorker.
    method.setAccessible(true);
  }

  // --- Điểm vào JobHandler — JobDispatcher gọi method này ---

  @Override
  public JobResult handle(Job job) {
    // Resolve từng argument theo resolver đã pre-compute.
    Object[] args = new Object[parameters.length];
    for (int i = 0; i < parameters.length; i++) {
      args[i] = resolvers[i].resolve(parameters[i], job);
    }
    try {
      return (JobResult) method.invoke(bean, args);
    } catch (IllegalAccessException iae) {
      throw new IllegalStateException(
          "Unable to invoke handler "
              + qualifiedName()
              + "; the method is inaccessible even after setAccessible(true)",
          iae);
    } catch (InvocationTargetException ite) {
      // Unwrap để dispatcher thấy đúng exception thật của developer
      // (BpmnErrorException, RuntimeException, ...).
      Throwable cause = ite.getCause();
      if (cause instanceof RuntimeException re) {
        throw re;
      }
      if (cause instanceof Error err) {
        throw err;
      }
      throw new IllegalStateException(
          "Handler "
              + qualifiedName()
              + " threw a checked exception; "
              + "handlers must declare only unchecked exceptions",
          cause);
    }
  }

  // --- Validate signature ---

  private void validateReturnType() {
    if (!JobResult.class.isAssignableFrom(method.getReturnType())) {
      throw new IllegalArgumentException(
          "Handler "
              + qualifiedName()
              + " must return JobResult (or a subtype); "
              + "actual return type is "
              + method.getReturnType().getName());
    }
  }

  /**
   * Tra resolver cho từng parameter và chặn sớm các lỗi signature: parameter không có resolver nào
   * support, hoặc có nhiều hơn 1 parameter @Variables.
   */
  private ArgumentResolver[] resolveAll(ArgumentResolverRegistry registry) {
    Parameter[] params = method.getParameters();
    ArgumentResolver[] chain = new ArgumentResolver[params.length];
    int variablesCount = 0;

    for (int i = 0; i < params.length; i++) {
      Parameter p = params[i];
      ArgumentResolver r = registry.findResolver(p);
      if (r == null) {
        throw new IllegalArgumentException(
            "Handler "
                + qualifiedName()
                + ", parameter #"
                + i
                + " ("
                + p.getType().getSimpleName()
                + " "
                + p.getName()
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
          "Handler "
              + qualifiedName()
              + " declares "
              + variablesCount
              + " @Variables parameters; at most one is allowed.");
    }
    return chain;
  }

  // --- Getter — JobWorkerBuilder dùng để fill default ---

  public Object getBean() {
    return bean;
  }

  public Method getMethod() {
    return method;
  }

  /** Trả {@code ClassName.methodName} đầy đủ, dùng cho log. */
  public String qualifiedName() {
    return method.getDeclaringClass().getSimpleName() + "." + method.getName();
  }

  // --- Object ---

  @Override
  public String toString() {
    return "HandlerMethodInvoker["
        + qualifiedName()
        + ", params="
        + Arrays.stream(parameters).map(Parameter::getType).map(Class::getSimpleName).toList()
        + "]";
  }
}
