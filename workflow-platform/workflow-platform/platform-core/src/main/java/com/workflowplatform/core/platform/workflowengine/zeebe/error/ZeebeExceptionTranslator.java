package com.workflowplatform.core.platform.workflowengine.zeebe.error;

import com.workflowplatform.core.shared.application.workflowengine.exception.WorkflowCommandRejectedException;
import com.workflowplatform.core.shared.application.workflowengine.exception.WorkflowCommandTimeoutException;
import com.workflowplatform.core.shared.application.workflowengine.exception.WorkflowEngineAuthenticationException;
import com.workflowplatform.core.shared.application.workflowengine.exception.WorkflowEngineException;
import com.workflowplatform.core.shared.application.workflowengine.exception.WorkflowEngineUnavailableException;
import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowEngineId;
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
        execute(operation, () -> {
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
        return new WorkflowCommandRejectedException(engineId, message, exception);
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
