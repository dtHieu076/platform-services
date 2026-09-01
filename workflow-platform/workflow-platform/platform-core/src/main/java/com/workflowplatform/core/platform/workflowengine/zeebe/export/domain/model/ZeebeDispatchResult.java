package com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model;

public record ZeebeDispatchResult(boolean handled, String handlerName, String message) {
    public static ZeebeDispatchResult handled(String handlerName) {
        return new ZeebeDispatchResult(true, handlerName, null);
    }
    public static ZeebeDispatchResult skipped(String message) {
        return new ZeebeDispatchResult(false, null, message);
    }
}
