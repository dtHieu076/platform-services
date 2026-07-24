package com.workflowplatform.sdk.client;

import com.workflowplatform.sdk.api.VariableConverter;
import com.workflowplatform.sdk.client.heartbeat.HeartbeatOperations;
import com.workflowplatform.sdk.client.heartbeat.HeartbeatOperationsFactory;
import com.workflowplatform.sdk.client.job.JobOperations;
import com.workflowplatform.sdk.client.job.JobOperationsFactory;
import com.workflowplatform.sdk.client.message.MessageOperations;
import com.workflowplatform.sdk.client.message.MessageOperationsFactory;
import com.workflowplatform.sdk.client.process.ProcessInstanceOperations;
import com.workflowplatform.sdk.client.process.ProcessInstanceOperationsFactory;
import com.workflowplatform.sdk.client.signal.SignalOperations;
import com.workflowplatform.sdk.client.signal.SignalOperationsFactory;
import com.workflowplatform.sdk.client.usertask.UserTaskOperations;
import com.workflowplatform.sdk.client.usertask.UserTaskOperationsFactory;
import com.workflowplatform.sdk.client.worker.WorkerOperations;
import com.workflowplatform.sdk.client.worker.WorkerOperationsFactory;
import com.workflowplatform.sdk.transport.HttpClient;
import com.workflowplatform.sdk.transport.HttpInterceptor;
import com.workflowplatform.sdk.transport.serialization.JacksonVariableConverter;
import com.workflowplatform.sdk.worker.JobWorkerBuilder;
import com.workflowplatform.sdk.worker.config.JobSourceMode;
import java.util.List;
import java.util.Objects;

public final class WorkflowPlatformClient {

    private final HttpClient http;

    private final WorkerOperations workerOps;
    private final JobOperations jobOps;
    private final HeartbeatOperations heartbeatOps;
    private final ProcessInstanceOperations processInstanceOps;
    private final MessageOperations messageOps;
    private final SignalOperations signalOps;
    private final UserTaskOperations userTaskOps;
    private final VariableConverter variableConverter;
    private final JobSourceMode mode;

    public WorkflowPlatformClient(WorkflowPlatformConfig config) {
        this(config, List.of());
    }

    public WorkflowPlatformClient(WorkflowPlatformConfig config, List<HttpInterceptor> interceptors) {
        Objects.requireNonNull(config, "config must not be null");
        Objects.requireNonNull(interceptors, "interceptors must not be null");

        this.http = HttpClient.builder()
                .baseUrl(config.getUrl())
                .apiVersion(config.getApiVersion())
                .apiKey(config.getApiKey())
                .environment(config.getEnvironment())
                .defaultTimeout(config.getDefaultTimeout())
                .retryPolicy(config.getRetryPolicy())
                .interceptors(interceptors)
                .build();

        this.workerOps = WorkerOperationsFactory.create(http);
        this.jobOps = JobOperationsFactory.create(http, config.getLongPollTimeout());
        this.heartbeatOps = HeartbeatOperationsFactory.create(http);
        this.processInstanceOps = ProcessInstanceOperationsFactory.create(http);
        this.messageOps = MessageOperationsFactory.create(http);
        this.signalOps = SignalOperationsFactory.create(http);
        this.userTaskOps = UserTaskOperationsFactory.create(http);
        this.variableConverter = new JacksonVariableConverter();
        this.mode = config.getMode();
    }

    public WorkerOperations worker() {
        return workerOps;
    }

    public JobOperations job() {
        return jobOps;
    }

    public HeartbeatOperations heartbeat() {
        return heartbeatOps;
    }

    public ProcessInstanceOperations processInstance() {
        return processInstanceOps;
    }

    public MessageOperations message() {
        return messageOps;
    }

    public SignalOperations signal() {
        return signalOps;
    }

    public UserTaskOperations userTask() {
        return userTaskOps;
    }

    public HttpClient getHttpClient() {
        return http;
    }

    public JobWorkerBuilder newJobWorker() {
        return new JobWorkerBuilder(jobOps, heartbeatOps, variableConverter, mode);
    }
}