package com.yourplatform.sdk;

import com.fasterxml.jackson.databind.JsonNode;
import com.yourplatform.sdk.config.PlatformConfig;
import com.yourplatform.sdk.domain.HeartbeatOperations;
import com.yourplatform.sdk.domain.JobOperations;
import com.yourplatform.sdk.domain.ProcessInstanceOperations;
import com.yourplatform.sdk.domain.WorkerOperations;
import com.yourplatform.sdk.internal.HttpClient;
import com.yourplatform.sdk.internal.JsonMapper;
import com.yourplatform.sdk.internal.LongPollingSupport;
import com.yourplatform.sdk.model.request.CompleteJobRequest;
import com.yourplatform.sdk.model.request.FailJobRequest;
import com.yourplatform.sdk.model.request.FetchJobsRequest;
import com.yourplatform.sdk.model.request.HeartbeatRequest;
import com.yourplatform.sdk.model.request.RegisterWorkerRequest;
import com.yourplatform.sdk.model.request.StartProcessInstanceRequest;
import com.yourplatform.sdk.model.request.ThrowBpmnErrorRequest;
import com.yourplatform.sdk.model.response.CompleteJobResponse;
import com.yourplatform.sdk.model.response.FailJobResponse;
import com.yourplatform.sdk.model.response.FetchJobsResponse;
import com.yourplatform.sdk.model.response.HeartbeatResponse;
import com.yourplatform.sdk.model.response.ProcessInstanceDetailResponse;
import com.yourplatform.sdk.model.response.ProcessInstanceResponse;
import com.yourplatform.sdk.model.response.RegisterWorkerResponse;
import com.yourplatform.sdk.model.response.ThrowBpmnErrorResponse;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Single public entry point of platform-sdk.
 *
 * <pre>{@code
 * PlatformClient client = new PlatformClient(PlatformConfig.builder()
 *     .url("https://workflow.internal/api/v1")
 *     .apiKey("svc_xxx")
 *     .build());
 *
 * client.worker().register(...);
 * FetchJobsResponse jobs = client.job().fetch(...);
 * client.job().complete(jobKey, ...);
 * }</pre>
 */
public final class PlatformClient {

    private final WorkerOperations workerOperations;
    private final JobOperations jobOperations;
    private final HeartbeatOperations heartbeatOperations;
    private final ProcessInstanceOperations processInstanceOperations;

    public PlatformClient(PlatformConfig config) {
        HttpClient http = new HttpClient(config);
        this.workerOperations = new WorkerOperationsImpl(http);
        this.jobOperations = new JobOperationsImpl(http, config);
        this.heartbeatOperations = new HeartbeatOperationsImpl(http);
        this.processInstanceOperations = new ProcessInstanceOperationsImpl(http);
    }

    public WorkerOperations worker() {
        return workerOperations;
    }

    public JobOperations job() {
        return jobOperations;
    }

    public HeartbeatOperations heartbeat() {
        return heartbeatOperations;
    }

    public ProcessInstanceOperations processInstance() {
        return processInstanceOperations;
    }

    // ---------------------------------------------------------------
    // package-private implementations â€” never exposed as public types
    // ---------------------------------------------------------------

    private static final class WorkerOperationsImpl implements WorkerOperations {
        private final HttpClient http;

        WorkerOperationsImpl(HttpClient http) {
            this.http = http;
        }

        @Override
        public RegisterWorkerResponse register(RegisterWorkerRequest request) {
            JsonNode data = http.post("/sdk/workers/register", request);
            return JsonMapper.convert(data, RegisterWorkerResponse.class);
        }
    }

    private static final class JobOperationsImpl implements JobOperations {
        private final HttpClient http;
        private final PlatformConfig config;

        JobOperationsImpl(HttpClient http, PlatformConfig config) {
            this.http = http;
            this.config = config;
        }

        @Override
        public FetchJobsResponse fetch(FetchJobsRequest request) {
            Map<String, Object> query = new LinkedHashMap<>();
            query.put("worker_id", request.getWorkerId());
            query.put("topic_names", request.getTopicNames());
            query.put("max_jobs", request.getMaxJobs());
            query.put("job_timeout_ms", request.getJobTimeoutMs());
            query.put("long_poll_ms", request.getLongPollMs());

            var timeout = LongPollingSupport.effectiveTimeout(config.getLongPollTimeout(), request.getLongPollMs());
            JsonNode data = http.get("/sdk/jobs/fetch", query, timeout);
            return JsonMapper.convert(data, FetchJobsResponse.class);
        }

        @Override
        public CompleteJobResponse complete(long jobKey, CompleteJobRequest request) {
            JsonNode data = http.post("/sdk/jobs/" + jobKey + "/complete", request);
            return JsonMapper.convert(data, CompleteJobResponse.class);
        }

        @Override
        public FailJobResponse fail(long jobKey, FailJobRequest request) {
            JsonNode data = http.post("/sdk/jobs/" + jobKey + "/fail", request);
            return JsonMapper.convert(data, FailJobResponse.class);
        }

        @Override
        public ThrowBpmnErrorResponse throwBpmnError(long jobKey, ThrowBpmnErrorRequest request) {
            JsonNode data = http.post("/sdk/jobs/" + jobKey + "/bpmn-error", request);
            return JsonMapper.convert(data, ThrowBpmnErrorResponse.class);
        }
    }

    private static final class HeartbeatOperationsImpl implements HeartbeatOperations {
        private final HttpClient http;

        HeartbeatOperationsImpl(HttpClient http) {
            this.http = http;
        }

        @Override
        public HeartbeatResponse send(HeartbeatRequest request) {
            JsonNode data = http.post("/sdk/heartbeat", request);
            return JsonMapper.convert(data, HeartbeatResponse.class);
        }
    }

    private static final class ProcessInstanceOperationsImpl implements ProcessInstanceOperations {
        private final HttpClient http;

        ProcessInstanceOperationsImpl(HttpClient http) {
            this.http = http;
        }

        @Override
        public ProcessInstanceResponse start(StartProcessInstanceRequest request) {
            JsonNode data = http.post("/process-instances", request);
            return JsonMapper.convert(data, ProcessInstanceResponse.class);
        }

        @Override
        public ProcessInstanceDetailResponse get(String instanceId) {
            JsonNode data = http.get("/process-instances/" + instanceId, null);
            return JsonMapper.convert(data, ProcessInstanceDetailResponse.class);
        }
    }
}
