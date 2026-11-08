package com.workflowplatform.core.selfhealing.pipeline.agent.tool;

import com.workflowplatform.core.jobgateway.dto.WsMessages;
import com.workflowplatform.core.jobgateway.session.WorkerSession;
import com.workflowplatform.core.jobgateway.session.WorkerSessionRegistry;
import com.workflowplatform.core.selfhealing.domain.entity.JobRecordEntity;
import com.workflowplatform.core.selfhealing.domain.enums.RiskTier;
import com.workflowplatform.core.selfhealing.domain.enums.ToolKind;
import com.workflowplatform.core.selfhealing.integration.workersession.WorkerSessionSourcePort;
import com.workflowplatform.core.selfhealing.repository.JobRecordRepository;
import lombok.RequiredArgsConstructor;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/*
Bao gồm: xem lịch sử job, kéo log worker qua WebSocket, xem trạng thái worker.
*/

@Configuration
@RequiredArgsConstructor
public class JobWorkerReadTools {

    private final JobRecordRepository jobRecords;
    private final WorkerSessionSourcePort workers;
    private final WorkerSessionRegistry registry;

    @Bean
    AgentTool getJobHistory() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "get_job_history",
                        "Lịch sử job của instance hoặc element: state, retries, duration, worker, error.",
                        ToolKind.READ, RiskTier.LOW, Set.of(), false, 10, 5000)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "instanceId", Map.of("type", "string", "format", "uuid"),
                                        "elementId", Map.of("type", "string"),
                                        "limit", Map.of("type", "integer", "minimum", 1, "maximum", 50))))),
                (ctx, args) -> {
                    UUID instanceId = AgentTool.uuidArg(args, "instanceId");
                    String elementId = AgentTool.strArg(args, "elementId", null);
                    int limit = Math.min(AgentTool.intArg(args, "limit", 10), 50);

                    List<JobRecordEntity> records;
                    if (instanceId != null) {
                        ctx.requireInScope(instanceId);
                        records = jobRecords.findByProcessInstanceIdOrderByCreatedAtAsc(instanceId);
                    } else {
                        var ids = ctx.failure().getAffectedInstanceIds();
                        if (ids == null || ids.isEmpty()) {
                            return AgentTool.ToolResult.ok(Map.of("jobs", List.of()), null);
                        }
                        records = new ArrayList<>();
                        for (UUID id : ids) {
                            records.addAll(jobRecords.findByProcessInstanceIdOrderByCreatedAtAsc(id));
                            if (records.size() >= limit)
                                break;
                        }
                    }
                    var filtered = records.stream()
                            .filter(r -> elementId == null || elementId.equals(r.getElementId()))
                            .limit(limit)
                            .map(r -> {
                                Map<String, Object> m = new LinkedHashMap<>();
                                m.put("jobKey", r.getZeebeJobKey());
                                m.put("state", String.valueOf(r.getState()));
                                m.put("elementId", String.valueOf(r.getElementId()));
                                m.put("topicName", String.valueOf(r.getTopicName()));
                                m.put("workerId", String.valueOf(r.getWorkerId()));
                                m.put("retryCount", r.getRetryCount());
                                m.put("retryRemaining", r.getRetryRemaining());
                                m.put("errorClass", String.valueOf(r.getErrorClass()));
                                m.put("errorMessage", r.getErrorMessage());
                                m.put("durationMs", r.getDurationMs());
                                return m;
                            })
                            .toList();
                    return AgentTool.ToolResult.ok(Map.of("jobs", filtered), null);
                });
    }

    @Bean
    AgentTool getWorkerLogs() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "get_worker_logs",
                        "Kéo log và stack trace từ worker (qua WebSocket). Nếu worker offline hoặc SDK cũ → "
                                + "trả lý do rõ ràng.",
                        ToolKind.READ, RiskTier.LOW, Set.of(), false, 10, 10000)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "jobKey", Map.of("type", "integer"),
                                        "fromMinutesAgo", Map.of("type", "integer", "minimum", 1, "maximum", 60),
                                        "maxLines", Map.of("type", "integer", "minimum", 1, "maximum", 500)),
                                "required", List.of("jobKey")))),
                (ctx, args) -> {
                    Long jobKey = AgentTool.longArg(args, "jobKey");
                    if (jobKey == null)
                        return AgentTool.ToolResult.error("JOB_KEY_REQUIRED");
                    int fromMin = Math.min(AgentTool.intArg(args, "fromMinutesAgo", 10), 60);
                    int maxLines = Math.min(AgentTool.intArg(args, "maxLines", 200), 500);

                    var rec = jobRecords.findByZeebeJobKey(jobKey).orElse(null);
                    if (rec == null) {
                        return AgentTool.ToolResult.ok(
                                Map.of("available", false, "reason", "JOB_RECORD_NOT_FOUND"), null);
                    }
                    String workerId = rec.getWorkerId();
                    if (workerId == null || workerId.isBlank()) {
                        return AgentTool.ToolResult.ok(
                                Map.of("available", false, "reason", "NO_WORKER_ASSIGNED"), null);
                    }
                    if (registry == null) {
                        return AgentTool.ToolResult.ok(
                                Map.of("available", false, "reason", "WORKER_REGISTRY_UNAVAILABLE"), null);
                    }
                    WorkerSession session = registry.all().stream()
                            .filter(s -> workerId.equals(s.getWorkerId()))
                            .findFirst().orElse(null);
                    if (session == null) {
                        return AgentTool.ToolResult.ok(
                                Map.of("available", false, "reason", "WORKER_OFFLINE",
                                        "workerId", workerId),
                                null);
                    }
                    if (!session.supportsContextPull()) {
                        return AgentTool.ToolResult.ok(
                                Map.of("available", false, "reason", "SDK_TOO_OLD_NO_CONTEXT_PULL",
                                        "workerId", workerId),
                                null);
                    }

                    Instant now = ctx.now();
                    Instant from = now.minus(Duration.ofMinutes(fromMin));
                    Instant to = now.plusSeconds(30);
                    String requestId = UUID.randomUUID().toString();
                    CompletableFuture<WsMessages.ContextPullResponse> future;
                    try {
                        future = registry.registerPendingPull(requestId, workerId);
                    } catch (RuntimeException ex) {
                        return AgentTool.ToolResult.error("REGISTER_PULL_FAILED: " + ex.getMessage());
                    }
                    try {
                        session.send(new WsMessages.ContextPullRequest(
                                requestId, jobKey, from.toString(), to.toString(), maxLines));
                    } catch (RuntimeException ex) {
                        registry.failPendingPulls(workerId, "SEND_FAILED");
                        return AgentTool.ToolResult.error("SEND_FAILED: " + ex.getMessage());
                    }

                    WsMessages.ContextPullResponse resp;
                    try {
                        resp = future.orTimeout(1500, TimeUnit.MILLISECONDS).get(2000, TimeUnit.MILLISECONDS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return AgentTool.ToolResult.error("INTERRUPTED");
                    } catch (Exception ex) {
                        return AgentTool.ToolResult.ok(
                                Map.of("available", false, "reason", "PULL_TIMEOUT"), null);
                    }
                    if (resp == null) {
                        return AgentTool.ToolResult.ok(
                                Map.of("available", false, "reason", "PULL_TIMEOUT"), null);
                    }
                    if (resp.errorReason() != null && !resp.errorReason().isBlank()) {
                        return AgentTool.ToolResult.ok(
                                Map.of("available", false, "reason", "WORKER_ERROR",
                                        "error", resp.errorReason()),
                                null);
                    }
                    Map<String, Object> out = new LinkedHashMap<>();
                    out.put("available", true);
                    out.put("workerId", workerId);
                    out.put("logLines", resp.logLines() == null ? List.of() : resp.logLines());
                    out.put("stackTrace", resp.stackTrace() == null ? "" : resp.stackTrace());
                    return AgentTool.ToolResult.ok(out, null);
                });
    }

    @Bean
    AgentTool getWorkerStatus() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "get_worker_status",
                        "Trạng thái worker: heartbeat, SDK version, topics, context pull support.",
                        ToolKind.READ, RiskTier.LOW, Set.of(), false, 5, 2000)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "workerId", Map.of("type", "string"),
                                        "serviceId", Map.of("type", "string", "format", "uuid"))))),
                (ctx, args) -> {
                    String workerId = AgentTool.strArg(args, "workerId", null);
                    String serviceId = AgentTool.strArg(args, "serviceId", null);
                    if (workerId != null) {
                        var opt = workers.findByWorkerId(workerId);
                        if (opt.isEmpty()) {
                            return AgentTool.ToolResult.ok(
                                    Map.of("online", false, "workerId", workerId), null);
                        }
                        return AgentTool.ToolResult.ok(toWorkerMap(opt.get()), null);
                    }
                    if (serviceId != null) {
                        try {
                            UUID.fromString(serviceId);
                        } catch (IllegalArgumentException ex) {
                            return AgentTool.ToolResult.error("INVALID_SERVICE_ID");
                        }
                        List<WorkerSessionSourcePort.WorkerSnapshot> list =
                                workers.findActiveSessions(serviceId);
                        return AgentTool.ToolResult.ok(Map.of(
                                "serviceId", serviceId,
                                "online", !list.isEmpty(),
                                "workers", list.stream().map(this::toWorkerMap).toList()), null);
                    }
                    return AgentTool.ToolResult.error("WORKER_ID_OR_SERVICE_ID_REQUIRED");
                });
    }

    private Map<String, Object> toWorkerMap(WorkerSessionSourcePort.WorkerSnapshot w) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("online", true);
        m.put("workerId", w.workerId());
        m.put("serviceId", w.serviceId() == null ? null : w.serviceId().toString());
        m.put("sdkVersion", String.valueOf(w.sdkVersion()));
        m.put("grantedTopics", w.grantedTopics() == null ? List.of() : w.grantedTopics());
        m.put("lastHeartbeat", String.valueOf(w.lastHeartbeat()));
        m.put("supportsContextPull", w.supportsContextPull());
        return m;
    }
}