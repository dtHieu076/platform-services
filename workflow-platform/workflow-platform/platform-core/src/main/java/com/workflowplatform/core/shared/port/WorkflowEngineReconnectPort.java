package com.workflowplatform.core.shared.port;

/**
 * Port để module khác yêu cầu jobgateway reconnect lại các stream tới workflow engine.
 *
 * <p>Dùng khi phát hiện engine đã bị reset state (NOT_FOUND khi start instance), stream cũ vẫn
 * "trông sống" nhưng broker không còn route job.
 */
public interface WorkflowEngineReconnectPort {

  void forceReconnectAll(String reason);
}
