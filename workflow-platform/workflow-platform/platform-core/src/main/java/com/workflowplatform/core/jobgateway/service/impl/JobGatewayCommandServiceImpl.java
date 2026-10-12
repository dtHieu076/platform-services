package com.workflowplatform.core.jobgateway.service.impl;

import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.RetryBackoff;
import com.workflowplatform.core.jobgateway.integration.JobCommandPort;
import com.workflowplatform.core.jobgateway.service.JobGatewayCommandService;
import com.workflowplatform.core.jobgateway.service.WorkerSessionService;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobGatewayCommandServiceImpl implements JobGatewayCommandService {

  private final JobCommandPort jobs;
  private final WorkerSessionService sessions;

  @Override
  public void complete(String sessionId, long jobKey, Map<String, Object> variables) {
    try {
      jobs.complete(JobKey.of(jobKey), variables);
      sessions.onJobFinished(sessionId, jobKey);
    } catch (RuntimeException e) {
      log.warn(
          "ws_complete_failed sessionId={} jobKey={} error={}", sessionId, jobKey, e.getMessage());
    }
  }

  @Override
  public void fail(
      String sessionId,
      long jobKey,
      String errorMessage,
      String errorDetails,
      Long retryBackoffMs) {
    try {
      jobs.fail(JobKey.of(jobKey), errorMessage, errorDetails, RetryBackoff.of(retryBackoffMs));
      sessions.onJobFinished(sessionId, jobKey);
    } catch (RuntimeException e) {
      log.warn("ws_fail_failed sessionId={} jobKey={} error={}", sessionId, jobKey, e.getMessage());
    }
  }

  @Override
  public void throwBpmnError(
      String sessionId,
      long jobKey,
      String errorCode,
      String errorMessage,
      Map<String, Object> variables) {
    try {
      jobs.throwBpmnError(JobKey.of(jobKey), errorCode, errorMessage, variables);
      sessions.onJobFinished(sessionId, jobKey);
    } catch (RuntimeException e) {
      log.warn(
          "ws_bpmn_error_failed sessionId={} jobKey={} error={}",
          sessionId,
          jobKey,
          e.getMessage());
    }
  }
}
