package com.workflowplatform.core.selfhealing.agents.incident.tool;

import com.workflowplatform.core.job.repository.JobProjectionRepository;
import com.workflowplatform.core.jobgateway.dto.WsMessages;
import com.workflowplatform.core.jobgateway.session.WorkerSession;
import com.workflowplatform.core.jobgateway.session.WorkerSessionRegistry;
import com.workflowplatform.core.selfhealing.core.tool.AgentTool;
import com.workflowplatform.core.selfhealing.domain.agent.enums.RiskTier;
import com.workflowplatform.core.selfhealing.domain.agent.enums.ToolKind;
import com.workflowplatform.core.selfhealing.domain.platform.entity.JobRecordEntity;
import com.workflowplatform.core.selfhealing.integration.workersession.WorkerSessionSourcePort;
import com.workflowplatform.core.selfhealing.repository.JobRecordRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/*
 * Bao gồm:
 * - Xem lịch sử Job.
 * - Kéo log Worker qua WebSocket.
 * - Xem trạng thái Worker.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class JobWorkerReadTools {

  private final JobRecordRepository jobRecords;
  private final WorkerSessionSourcePort workers;
  private final WorkerSessionRegistry registry;
  private final JobProjectionRepository jobProjections;

  // ============================================================
  // GET JOB HISTORY
  // ============================================================

  @Bean
  AgentTool getJobHistory() {

    return new AgentTool.SimpleTool(
        AgentTool.ToolSpec.of(
                "get_job_history",
                "Job history for an instance or element: state, retries, duration, worker, error.",
                ToolKind.READ,
                RiskTier.LOW,
                Set.of(),
                false,
                10,
                5000)
            .withSchema(
                AgentTool.json(
                    Map.of(
                        "type",
                        "object",
                        "properties",
                        Map.of(
                            "instanceId",
                            Map.of("type", "string", "format", "uuid"),
                            "elementId",
                            Map.of("type", "string"),
                            "limit",
                            Map.of(
                                "type", "integer",
                                "minimum", 1,
                                "maximum", 50))))),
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

              if (records.size() >= limit) {
                break;
              }
            }
          }

          var filtered =
              records.stream()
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

  // ============================================================
  // GET WORKER LOGS
  // ============================================================

  @Bean
  AgentTool getWorkerLogs() {

    return new AgentTool.SimpleTool(
        AgentTool.ToolSpec.of(
                "get_worker_logs",
                "Fetch worker logs and stack traces through WebSocket. "
                    + "Returns the reason if the worker is offline "
                    + "or no response is received.",
                ToolKind.READ,
                RiskTier.LOW,
                Set.of(),
                false,
                10,
                10000)
            .withSchema(
                AgentTool.json(
                    Map.of(
                        "type",
                        "object",
                        "properties",
                        Map.of(
                            "jobKey",
                            Map.of("type", "integer"),
                            "fromMinutesAgo",
                            Map.of(
                                "type", "integer",
                                "minimum", 1,
                                "maximum", 60),
                            "maxLines",
                            Map.of(
                                "type", "integer",
                                "minimum", 1,
                                "maximum", 500)),
                        "required",
                        List.of("jobKey")))),
        (ctx, args) -> {
          Long jobKey = AgentTool.longArg(args, "jobKey");

          if (jobKey == null) {
            return AgentTool.ToolResult.error("JOB_KEY_REQUIRED");
          }

          int fromMin = Math.max(1, Math.min(AgentTool.intArg(args, "fromMinutesAgo", 10), 60));

          int maxLines = Math.max(1, Math.min(AgentTool.intArg(args, "maxLines", 200), 500));

          // ------------------------------------------------------
          // 1. Find Job projection to identify assigned Worker
          // ------------------------------------------------------

          var rec = jobProjections.findProjectionByZeebeKeyNative(jobKey).orElse(null);

          log.info(
              "get_worker_logs_projection_lookup jobKey={} found={} workerId={}",
              jobKey,
              rec != null,
              rec != null ? rec.getWorkerInstanceId() : null);

          if (rec == null) {

            return AgentTool.ToolResult.ok(
                Map.of("available", false, "reason", "JOB_PROJECTION_NOT_FOUND"), null);
          }

          String workerId = rec.getWorkerInstanceId();

          if (workerId == null || workerId.isBlank()) {

            return AgentTool.ToolResult.ok(
                Map.of("available", false, "reason", "NO_WORKER_ASSIGNED"), null);
          }

          // ------------------------------------------------------
          // 2. Check Worker session
          // ------------------------------------------------------

          if (registry == null) {

            return AgentTool.ToolResult.ok(
                Map.of("available", false, "reason", "WORKER_REGISTRY_UNAVAILABLE"), null);
          }

          WorkerSession session =
              registry.all().stream()
                  .filter(s -> workerId.equals(s.getWorkerId()))
                  .findFirst()
                  .orElse(null);

          if (session == null) {

            return AgentTool.ToolResult.ok(
                Map.of("available", false, "reason", "WORKER_OFFLINE", "workerId", workerId), null);
          }

          // ------------------------------------------------------
          // 3. Build Context Pull request
          // ------------------------------------------------------

          Instant now = ctx.now();

          Instant from = now.minus(Duration.ofMinutes(fromMin));

          Instant to = now.plusSeconds(30);

          String requestId = UUID.randomUUID().toString();

          CompletableFuture<WsMessages.ContextPullResponse> future;

          // Register pending request before sending WebSocket message.
          try {

            future = registry.registerPendingPull(requestId, workerId);

          } catch (RuntimeException ex) {

            log.error(
                "get_worker_logs_register_pull_failed jobKey={} workerId={} requestId={}",
                jobKey,
                workerId,
                requestId,
                ex);

            return AgentTool.ToolResult.error("REGISTER_PULL_FAILED: " + ex.getMessage());
          }

          // ------------------------------------------------------
          // 4. Send Core → Worker request
          // ------------------------------------------------------

          try {

            session.send(
                WsMessages.ContextPullRequest.of(
                    requestId, jobKey, from.toString(), to.toString(), maxLines));

            log.info(
                "get_worker_logs_pull_sent jobKey={} workerId={} requestId={}",
                jobKey,
                workerId,
                requestId);

          } catch (RuntimeException ex) {

            log.error(
                "get_worker_logs_send_failed jobKey={} workerId={} requestId={}",
                jobKey,
                workerId,
                requestId,
                ex);

            registry.failPendingPulls(workerId, "SEND_FAILED");

            return AgentTool.ToolResult.error("SEND_FAILED: " + ex.getMessage());
          }

          // ------------------------------------------------------
          // 5. Wait for Worker → Core response
          // ------------------------------------------------------

          WsMessages.ContextPullResponse resp;

          try {

            resp = future.orTimeout(1500, TimeUnit.MILLISECONDS).get(2000, TimeUnit.MILLISECONDS);

          } catch (InterruptedException ex) {

            Thread.currentThread().interrupt();

            log.warn(
                "get_worker_logs_interrupted jobKey={} workerId={} requestId={}",
                jobKey,
                workerId,
                requestId);

            return AgentTool.ToolResult.error("INTERRUPTED");

          } catch (Exception ex) {

            log.warn(
                "get_worker_logs_pull_failed jobKey={} workerId={} requestId={} error={}",
                jobKey,
                workerId,
                requestId,
                ex.toString(),
                ex);

            return AgentTool.ToolResult.ok(
                Map.of("available", false, "reason", "PULL_TIMEOUT"), null);
          }

          if (resp == null) {

            log.warn(
                "get_worker_logs_empty_response jobKey={} workerId={} requestId={}",
                jobKey,
                workerId,
                requestId);

            return AgentTool.ToolResult.ok(
                Map.of("available", false, "reason", "PULL_TIMEOUT"), null);
          }

          // ------------------------------------------------------
          // 6. Handle Worker error response
          // ------------------------------------------------------

          if (resp.errorReason() != null && !resp.errorReason().isBlank()) {

            log.warn(
                "get_worker_logs_worker_error jobKey={} workerId={} requestId={} reason={}",
                jobKey,
                workerId,
                requestId,
                resp.errorReason());

            return AgentTool.ToolResult.ok(
                Map.of("available", false, "reason", "WORKER_ERROR", "error", resp.errorReason()),
                null);
          }

          // ------------------------------------------------------
          // 7. Return logs
          // ------------------------------------------------------

          Map<String, Object> out = new LinkedHashMap<>();

          out.put("available", true);
          out.put("workerId", workerId);
          out.put("logLines", resp.logLines() == null ? List.of() : resp.logLines());
          out.put("stackTrace", resp.stackTrace() == null ? "" : resp.stackTrace());

          log.info(
              "get_worker_logs_pull_completed jobKey={} workerId={} requestId={} logLineCount={}",
              jobKey,
              workerId,
              requestId,
              resp.logLines() == null ? 0 : resp.logLines().size());

          return AgentTool.ToolResult.ok(out, null);
        });
  }

  // ============================================================
  // GET WORKER STATUS
  // ============================================================

  @Bean
  AgentTool getWorkerStatus() {

    return new AgentTool.SimpleTool(
        AgentTool.ToolSpec.of(
                "get_worker_status",
                "Worker heartbeat, SDK version, topics, context-pull support.",
                ToolKind.READ,
                RiskTier.LOW,
                Set.of(),
                false,
                5,
                2000)
            .withSchema(
                AgentTool.json(
                    Map.of(
                        "type",
                        "object",
                        "properties",
                        Map.of(
                            "workerId",
                            Map.of("type", "string"),
                            "serviceId",
                            Map.of("type", "string", "format", "uuid"))))),
        (ctx, args) -> {
          String workerId = AgentTool.strArg(args, "workerId", null);

          String serviceId = AgentTool.strArg(args, "serviceId", null);

          if (workerId != null) {

            var opt = workers.findByWorkerId(workerId);

            if (opt.isEmpty()) {

              return AgentTool.ToolResult.ok(Map.of("online", false, "workerId", workerId), null);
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

            return AgentTool.ToolResult.ok(
                Map.of(
                    "serviceId",
                    serviceId,
                    "online",
                    !list.isEmpty(),
                    "workers",
                    list.stream().map(this::toWorkerMap).toList()),
                null);
          }

          return AgentTool.ToolResult.error("WORKER_ID_OR_SERVICE_ID_REQUIRED");
        });
  }

  // ============================================================
  // WORKER MAP
  // ============================================================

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
