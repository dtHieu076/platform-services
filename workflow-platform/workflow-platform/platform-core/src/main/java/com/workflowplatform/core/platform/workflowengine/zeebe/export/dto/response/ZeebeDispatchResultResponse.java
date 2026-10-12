package com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.response;

public record ZeebeDispatchResultResponse(
    boolean handled, String handlerName, String message) {

  public static ZeebeDispatchResultResponse handled(String handlerName) {
    return new ZeebeDispatchResultResponse(true, handlerName, null);
  }

  public static ZeebeDispatchResultResponse skipped(String message) {
    return new ZeebeDispatchResultResponse(false, null, message);
  }
}
