package com.workflowplatform.core.platform.workflowengine.zeebe.error;

import com.workflowplatform.core.shared.workflowengine.exception.WorkflowCommandRejectedException;
import com.workflowplatform.core.shared.workflowengine.exception.WorkflowCommandTimeoutException;
import com.workflowplatform.core.shared.workflowengine.exception.WorkflowEngineAuthenticationException;
import com.workflowplatform.core.shared.workflowengine.exception.WorkflowEngineException;
import com.workflowplatform.core.shared.workflowengine.exception.WorkflowEngineUnavailableException;
import com.workflowplatform.core.shared.workflowengine.exception.WorkflowResourceNotFoundException;
import com.workflowplatform.core.shared.workflowengine.model.WorkflowEngineId;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.util.Objects;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

public final class ZeebeExceptionTranslator {

  private final WorkflowEngineId engineId;

  public ZeebeExceptionTranslator(WorkflowEngineId engineId) {
    this.engineId = Objects.requireNonNull(engineId, "engineId");
  }

  public <T> T execute(String operation, Supplier<T> action) {
    Objects.requireNonNull(action, "action");
    try {
      return action.get();
    } catch (RuntimeException exception) {
      throw translate(operation, exception);
    }
  }

  public void execute(String operation, Runnable action) {
    execute(
        operation,
        () -> {
          action.run();
          return null;
        });
  }

  private RuntimeException translate(String operation, RuntimeException exception) {
    if (exception instanceof WorkflowEngineException) {
      return exception;
    }
    Throwable cause = unwrap(exception);
    String message = operation + " failed: " + safeMessage(cause);

    if (hasCause(cause, TimeoutException.class)) {
      return new WorkflowCommandTimeoutException(engineId, message, exception);
    }
    if (hasCause(cause, SecurityException.class)) {
      return new WorkflowEngineAuthenticationException(engineId, message, exception);
    }
    if (hasCause(cause, ConnectException.class)
        || hasCause(cause, NoRouteToHostException.class)
        || hasCause(cause, UnknownHostException.class)
        || hasCause(cause, SocketException.class)) {
      return new WorkflowEngineUnavailableException(engineId, message, exception);
    }
    // NOT_FOUND → resource not found
    if (hasGrpcStatus(cause, Status.Code.NOT_FOUND)) {
      return new WorkflowResourceNotFoundException(engineId, message, exception);
    }
    return new WorkflowCommandRejectedException(engineId, message, exception);
  }

  /** Dò tìm StatusRuntimeException với code chỉ định trong cause chain. */
  private boolean hasGrpcStatus(Throwable throwable, Status.Code expected) {
    Throwable current = throwable;
    while (current != null) {
      if (current instanceof StatusRuntimeException sre && sre.getStatus().getCode() == expected) {
        return true;
      }
      current = current.getCause();
    }
    return false;
  }

  private Throwable unwrap(Throwable throwable) {
    Throwable current = throwable;
    while (current instanceof CompletionException && current.getCause() != null) {
      current = current.getCause();
    }
    return current;
  }

  private boolean hasCause(Throwable throwable, Class<? extends Throwable> type) {
    Throwable current = throwable;
    while (current != null) {
      if (type.isInstance(current)) {
        return true;
      }
      current = current.getCause();
    }
    return false;
  }

  private String safeMessage(Throwable throwable) {
    return throwable.getMessage() == null || throwable.getMessage().isBlank()
        ? throwable.getClass().getSimpleName()
        : throwable.getMessage();
  }
}
