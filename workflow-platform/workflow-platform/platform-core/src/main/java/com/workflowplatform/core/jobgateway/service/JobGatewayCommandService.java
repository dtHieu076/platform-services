package com.workflowplatform.core.jobgateway.service;

import java.util.Map;

public interface JobGatewayCommandService {

  void complete(String sessionId, long jobKey, Map<String, Object> variables);

  void fail(
      String sessionId, long jobKey, String errorMessage, String errorDetails, Long retryBackoffMs);

  void throwBpmnError(
      String sessionId,
      long jobKey,
      String errorCode,
      String errorMessage,
      Map<String, Object> variables);
}
