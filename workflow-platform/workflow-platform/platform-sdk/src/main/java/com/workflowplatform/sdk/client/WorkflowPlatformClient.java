package com.workflowplatform.sdk.client;

import com.workflowplatform.sdk.api.transport.VariableConverter;
import com.workflowplatform.sdk.client.message.MessageOperations;
import com.workflowplatform.sdk.client.message.MessageOperationsFactory;
import com.workflowplatform.sdk.client.process.ProcessInstanceOperations;
import com.workflowplatform.sdk.client.process.ProcessInstanceOperationsFactory;
import com.workflowplatform.sdk.client.signal.SignalOperations;
import com.workflowplatform.sdk.client.signal.SignalOperationsFactory;
import com.workflowplatform.sdk.client.usertask.UserTaskOperations;
import com.workflowplatform.sdk.client.usertask.UserTaskOperationsFactory;
import com.workflowplatform.sdk.transport.HttpClient;
import com.workflowplatform.sdk.transport.HttpInterceptor;
import com.workflowplatform.sdk.transport.serialization.JacksonVariableConverter;
import com.workflowplatform.sdk.worker.JobWorkerBuilder;
import java.util.List;
import java.util.Objects;

/**
 * Entry point chính. Khởi tạo HttpClient, tạo sẵn các operations. Cung cấp newJobWorker() để tạo
 * worker builder.
 */
public final class WorkflowPlatformClient {

  private final HttpClient http;
  private final WorkflowPlatformConfig config;
  private final VariableConverter variableConverter;

  private final MessageOperations messageOps;
  private final SignalOperations signalOps;
  private final ProcessInstanceOperations processInstanceOps;
  private final UserTaskOperations userTaskOps;

  public WorkflowPlatformClient(WorkflowPlatformConfig config) {
    this(config, List.of());
  }

  public WorkflowPlatformClient(WorkflowPlatformConfig config, List<HttpInterceptor> interceptors) {
    this.config = Objects.requireNonNull(config, "config must not be null");
    Objects.requireNonNull(interceptors, "interceptors must not be null");

    this.http =
        HttpClient.builder()
            .baseUrl(config.getUrl())
            .apiVersion(config.getApiVersion())
            .apiKey(config.getApiKey())
            .environment(config.getEnvironment())
            .defaultTimeout(config.getDefaultTimeout())
            .retryPolicy(config.getRetryPolicy())
            .interceptors(interceptors)
            .build();

    this.messageOps = MessageOperationsFactory.create(http);
    this.signalOps = SignalOperationsFactory.create(http);
    this.processInstanceOps = ProcessInstanceOperationsFactory.create(http);
    this.userTaskOps = UserTaskOperationsFactory.create(http);
    this.variableConverter = new JacksonVariableConverter();
  }

  public MessageOperations message() {
    return messageOps;
  }

  public SignalOperations signal() {
    return signalOps;
  }

  public ProcessInstanceOperations processInstance() {
    return processInstanceOps;
  }

  public UserTaskOperations userTask() {
    return userTaskOps;
  }

  public HttpClient getHttpClient() {
    return http;
  }

  public JobWorkerBuilder newJobWorker() {
    return new JobWorkerBuilder(config, variableConverter);
  }
}
