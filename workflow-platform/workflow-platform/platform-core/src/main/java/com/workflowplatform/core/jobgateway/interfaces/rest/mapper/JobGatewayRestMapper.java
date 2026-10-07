package com.workflowplatform.core.jobgateway.interfaces.rest.mapper;

import com.workflowplatform.core.jobgateway.application.command.CompleteJobCommand;
import com.workflowplatform.core.jobgateway.application.command.FailJobCommand;
import com.workflowplatform.core.jobgateway.application.command.FetchJobsCommand;
import com.workflowplatform.core.jobgateway.application.command.HeartbeatCommand;
import com.workflowplatform.core.jobgateway.application.command.RegisterWorkerCommand;
import com.workflowplatform.core.jobgateway.application.command.ThrowBpmnErrorCommand;
import com.workflowplatform.core.jobgateway.application.view.ActivatedJobView;
import com.workflowplatform.core.jobgateway.application.view.CompleteJobView;
import com.workflowplatform.core.jobgateway.application.view.FailJobView;
import com.workflowplatform.core.jobgateway.application.view.FetchJobsView;
import com.workflowplatform.core.jobgateway.application.view.HeartbeatView;
import com.workflowplatform.core.jobgateway.application.view.RegisterWorkerView;
import com.workflowplatform.core.jobgateway.application.view.ThrowBpmnErrorView;
import com.workflowplatform.core.jobgateway.interfaces.rest.request.CompleteJobRequest;
import com.workflowplatform.core.jobgateway.interfaces.rest.request.FailJobRequest;
import com.workflowplatform.core.jobgateway.interfaces.rest.request.HeartbeatRequest;
import com.workflowplatform.core.jobgateway.interfaces.rest.request.RegisterWorkerRequest;
import com.workflowplatform.core.jobgateway.interfaces.rest.request.ThrowBpmnErrorRequest;
import com.workflowplatform.core.jobgateway.interfaces.rest.response.ActivatedJobResponse;
import com.workflowplatform.core.jobgateway.interfaces.rest.response.CompleteJobResponse;
import com.workflowplatform.core.jobgateway.interfaces.rest.response.FailJobResponse;
import com.workflowplatform.core.jobgateway.interfaces.rest.response.FetchJobsResponse;
import com.workflowplatform.core.jobgateway.interfaces.rest.response.HeartbeatResponse;
import com.workflowplatform.core.jobgateway.interfaces.rest.response.RegisterWorkerResponse;
import com.workflowplatform.core.jobgateway.interfaces.rest.response.ThrowBpmnErrorResponse;
import java.util.List;

public final class JobGatewayRestMapper {
  public RegisterWorkerCommand toCommand(
      String apiKey, String environment, RegisterWorkerRequest r) {
    return new RegisterWorkerCommand(
        apiKey,
        environment,
        r.workerId(),
        r.topicNames(),
        r.maxJobs(),
        r.jobTimeoutMs(),
        r.metadata());
  }

  public FetchJobsCommand toFetchCommand(
      String apiKey,
      String environment,
      String workerId,
      List<String> topicNames,
      Integer maxJobs,
      Long jobTimeoutMs,
      Long longPollMs) {
    return new FetchJobsCommand(
        apiKey, environment, workerId, topicNames, maxJobs, jobTimeoutMs, longPollMs);
  }

  public CompleteJobCommand toCommand(
      String apiKey, String environment, Long jobKey, CompleteJobRequest r) {
    return new CompleteJobCommand(apiKey, environment, jobKey, r.workerId(), r.variables());
  }

  public FailJobCommand toCommand(
      String apiKey, String environment, Long jobKey, FailJobRequest r) {
    return new FailJobCommand(
        apiKey,
        environment,
        jobKey,
        r.workerId(),
        r.errorMessage(),
        r.errorDetails(),
        r.retryBackoffMs());
  }

  public ThrowBpmnErrorCommand toCommand(
      String apiKey, String environment, Long jobKey, ThrowBpmnErrorRequest r) {
    return new ThrowBpmnErrorCommand(
        apiKey, environment, jobKey, r.workerId(), r.errorCode(), r.errorMessage(), r.variables());
  }

  public HeartbeatCommand toCommand(String apiKey, String environment, HeartbeatRequest r) {
    return new HeartbeatCommand(apiKey, environment, r.workerId(), r.activeJobKeys(), r.metadata());
  }

  public RegisterWorkerResponse toResponse(RegisterWorkerView v) {
    return new RegisterWorkerResponse(
        v.workerId(),
        v.serviceId(),
        v.serviceName(),
        v.grantedTopics(),
        v.rejectedTopics().stream()
            .map(rt -> new RegisterWorkerResponse.RejectedTopic(rt.topicName(), rt.reason()))
            .toList(),
        v.registeredAt());
  }

  public FetchJobsResponse toResponse(FetchJobsView v) {
    return new FetchJobsResponse(
        v.jobs().stream().map(this::toResponse).toList(), v.fetchedCount());
  }

  public ActivatedJobResponse toResponse(ActivatedJobView v) {
    return new ActivatedJobResponse(
        v.jobKey(),
        v.topicName(),
        v.processInstanceId(),
        v.processKey(),
        v.elementId(),
        v.elementName(),
        v.variables(),
        v.deadline(),
        v.retryCount());
  }

  public CompleteJobResponse toResponse(CompleteJobView v) {
    return new CompleteJobResponse(v.jobKey(), v.status(), v.completedAt());
  }

  public FailJobResponse toResponse(FailJobView v) {
    return new FailJobResponse(
        v.jobKey(), v.status(), v.retryRemaining(), v.incidentCreated(), v.incidentId());
  }

  public ThrowBpmnErrorResponse toResponse(ThrowBpmnErrorView v) {
    return new ThrowBpmnErrorResponse(v.jobKey(), v.status(), v.errorCode(), v.thrownAt());
  }

  public HeartbeatResponse toResponse(HeartbeatView v) {
    return new HeartbeatResponse(
        v.acknowledged(), v.extendedDeadlinesCount(), v.serverTimestamp(), v.requiresReregister());
  }
}
