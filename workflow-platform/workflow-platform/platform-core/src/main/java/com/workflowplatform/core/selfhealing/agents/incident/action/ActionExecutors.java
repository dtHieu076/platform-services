package com.workflowplatform.core.selfhealing.agents.incident.action;

import com.workflowplatform.core.incident.dto.IncidentContracts.ResolveIncidentRequest;
import com.workflowplatform.core.incident.dto.IncidentContracts.RetryIncidentRequest;
import com.workflowplatform.core.incident.repository.IncidentRepository;
import com.workflowplatform.core.incident.service.IncidentService;
import com.workflowplatform.core.processinstance.dto.request.MoveTokenRequest;
import com.workflowplatform.core.processinstance.dto.request.TerminateProcessInstanceRequest;
import com.workflowplatform.core.processinstance.dto.request.UpdateVariableRequest;
import com.workflowplatform.core.processinstance.service.ProcessInstanceCommandService;
import com.workflowplatform.core.selfhealing.core.action.ActionDefinition;
import com.workflowplatform.core.selfhealing.core.tool.AgentTool;
import com.workflowplatform.core.selfhealing.domain.agent.enums.RiskTier;
import com.workflowplatform.core.selfhealing.domain.incident.enums.RemediationActionType;
import com.workflowplatform.core.selfhealing.service.SelfHealingEnvironmentConfigService;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestTemplate;

/**
 * Nơi khai báo các action có thể thực thi.
 *
 * <p>Mỗi {@code @Bean ActionDefinition} = 1 action mới. Thêm action mới = thêm 1 method ở đây,
 * KHÔNG sửa tool layer / prompt / LLM. Đây là điểm mở rộng duy nhất của write path.
 *
 * <p>5 action hiện tại tương ứng 1-1 với 5 {@code @Bean} cũ trong {@code WriteTools.java}. Logic
 * bên trong executor giữ nguyên byte-for-byte.
 */
@Slf4j
@Configuration
public class ActionExecutors {

  private final IncidentRepository incidents;
  private final IncidentService incidentService;
  private final ProcessInstanceCommandService instanceCommands;
  private final SelfHealingEnvironmentConfigService envConfig;
  private final RestTemplate restTemplate;

  public ActionExecutors(
      IncidentRepository incidents,
      IncidentService incidentService,
      ProcessInstanceCommandService instanceCommands,
      SelfHealingEnvironmentConfigService envConfig,
      RestTemplateBuilder restTemplateBuilder) {
    this.incidents = incidents;
    this.incidentService = incidentService;
    this.instanceCommands = instanceCommands;
    this.envConfig = envConfig;
    this.restTemplate =
        restTemplateBuilder
            .setConnectTimeout(Duration.ofSeconds(5))
            .setReadTimeout(Duration.ofSeconds(15))
            .build();
  }

  // ═══════════════════════════════════════════════════════════
  // retry_incident (LOW)
  // ═══════════════════════════════════════════════════════════

  @Bean
  ActionDefinition retryIncidentAction() {
    return new ActionDefinition(
        RemediationActionType.RETRY,
        "retry_incident",
        "Retry open incidents (transient errors: 3rd party down, timeout). "
            + "Params: instanceId (UUID, optional — if omitted retries whole scope), "
            + "rationale (string, optional).",
        RiskTier.LOW,
        Set.of("environmentId", "actorId"),
        30,
        3000,
        AgentTool.jsonSchema(
            """
            {"type":"object","properties":{
              "instanceId":{"type":["string","null"],"format":"uuid"},
              "rationale":{"type":"string"}}}
            """),
        (ctx, args) -> {
          UUID single = AgentTool.uuidArg(args, "instanceId");
          List<UUID> targetInstances =
              single != null ? List.of(single) : new ArrayList<>(ctx.scope().affectedInstanceIds());
          if (single != null) ctx.requireInScope(single);

          if (targetInstances.isEmpty()) {
            return AgentTool.ToolResult.error("EMPTY_SCOPE: failure has no affected instances");
          }

          String rationale = AgentTool.strArg(args, "rationale", "self-healing retry");
          List<Map<String, Object>> results = new ArrayList<>();
          int retried = 0;
          for (UUID instanceId : targetInstances) {
            var openIncidents = incidents.findByProcessInstanceIdAndStatus(instanceId, "open");
            if (openIncidents.isEmpty()) {
              results.add(
                  Map.of("instanceId", instanceId.toString(), "status", "no_open_incident"));
              continue;
            }
            UUID incidentId = openIncidents.get(0).getId();
            try {
              incidentService.retry(
                  ctx.environmentId(),
                  incidentId,
                  new RetryIncidentRequest(padNote(rationale)),
                  null);
              retried++;
              results.add(
                  Map.of(
                      "instanceId",
                      instanceId.toString(),
                      "incidentId",
                      incidentId.toString(),
                      "status",
                      "retried"));
            } catch (RuntimeException ex) {
              results.add(
                  Map.of(
                      "instanceId",
                      instanceId.toString(),
                      "incidentId",
                      incidentId.toString(),
                      "status",
                      "failed",
                      "error",
                      String.valueOf(ex.getMessage())));
            }
          }
          return AgentTool.ToolResult.ok(
              Map.of("retried", retried, "total", targetInstances.size(), "details", results),
              null);
        });
  }

  // ═══════════════════════════════════════════════════════════
  // update_variable (MEDIUM)
  // ═══════════════════════════════════════════════════════════

  @Bean
  ActionDefinition updateVariableAction() {
    return new ActionDefinition(
        RemediationActionType.RESOLVE_WITH_VARIABLE,
        "update_variable",
        "Update one variable of an instance (wrong value/type). Resolves its open incident. "
            + "Params: instanceId (UUID, required), variableName (string, required), "
            + "value (any), rationale (string, optional).",
        RiskTier.MEDIUM,
        Set.of("environmentId", "actorId"),
        20,
        2000,
        AgentTool.jsonSchema(
            """
            {"type":"object","properties":{
              "instanceId":{"type":"string","format":"uuid"},
              "variableName":{"type":"string"},
              "value":{},
              "rationale":{"type":"string"}},
             "required":["instanceId","variableName"]}
            """),
        (ctx, args) -> {
          UUID instanceId = AgentTool.uuidArg(args, "instanceId");
          if (instanceId == null) return AgentTool.ToolResult.error("INSTANCE_ID_REQUIRED");
          ctx.requireInScope(instanceId);

          String variableName = AgentTool.strArg(args, "variableName", null);
          if (variableName == null || variableName.isBlank()) {
            return AgentTool.ToolResult.error("VARIABLE_NAME_REQUIRED");
          }
          Object value = args.get("value");
          String rationale = AgentTool.strArg(args, "rationale", "self-healing update variable");

          String auditReason =
              rationale.startsWith("[AI Agent]") ? rationale : "[AI Agent] " + rationale;
          try {
            instanceCommands.updateVariable(
                ctx.environmentId(),
                instanceId,
                new UpdateVariableRequest(
                    variableName, value, null, padNote(auditReason), Boolean.TRUE),
                null);

            UUID resolvedIncident = null;
            var openIncidents = incidents.findByProcessInstanceIdAndStatus(instanceId, "open");
            if (!openIncidents.isEmpty()) {
              resolvedIncident = openIncidents.get(0).getId();
              try {
                incidentService.resolve(
                    ctx.environmentId(),
                    resolvedIncident,
                    new ResolveIncidentRequest(padNote("resolved by variable update")),
                    null);
              } catch (RuntimeException ex) {
                log.warn(
                    "update_variable_incident_resolution_failed instanceId={} incidentId={}"
                        + " error={}",
                    instanceId,
                    resolvedIncident,
                    ex.getMessage(),
                    ex);
              }
            }

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("instanceId", instanceId.toString());
            out.put("variableName", variableName);
            out.put("after", value == null ? "null" : String.valueOf(value));
            if (resolvedIncident != null) {
              out.put("resolvedIncidentId", resolvedIncident.toString());
            }
            return AgentTool.ToolResult.ok(out, null);
          } catch (RuntimeException ex) {
            log.error(
                "update_variable_execution_failed instanceId={} variableName={} valueType={}"
                    + " error={}",
                instanceId,
                variableName,
                value == null ? "null" : value.getClass().getSimpleName(),
                ex.getMessage(),
                ex);

            return AgentTool.ToolResult.error("UPDATE_VARIABLE_FAILED: " + ex.getMessage());
          }
        });
  }

  // ═══════════════════════════════════════════════════════════
  // terminate_instance (HIGH)
  // ═══════════════════════════════════════════════════════════

  @Bean
  ActionDefinition terminateInstanceAction() {
    return new ActionDefinition(
        RemediationActionType.CANCEL_INSTANCE,
        "terminate_instance",
        "Terminate one process instance. Irreversible; always needs approval. "
            + "Params: instanceId (UUID, required), rationale (string, optional).",
        RiskTier.HIGH,
        Set.of("environmentId", "actorId"),
        20,
        1000,
        AgentTool.jsonSchema(
            """
            {"type":"object","properties":{
              "instanceId":{"type":"string","format":"uuid"},
              "rationale":{"type":"string"}},
             "required":["instanceId"]}
            """),
        (ctx, args) -> {
          UUID instanceId = AgentTool.uuidArg(args, "instanceId");
          if (instanceId == null) return AgentTool.ToolResult.error("INSTANCE_ID_REQUIRED");
          ctx.requireInScope(instanceId);
          String rationale = AgentTool.strArg(args, "rationale", "self-healing terminate");
          try {
            instanceCommands.terminate(
                ctx.environmentId(),
                instanceId,
                new TerminateProcessInstanceRequest(
                    padNote(rationale), Boolean.FALSE, Boolean.TRUE),
                null);
            return AgentTool.ToolResult.ok(
                Map.of("instanceId", instanceId.toString(), "status", "terminated"), null);
          } catch (RuntimeException ex) {
            return AgentTool.ToolResult.error("TERMINATE_FAILED: " + ex.getMessage());
          }
        });
  }

  // ═══════════════════════════════════════════════════════════
  // move_token (HIGH)
  // ═══════════════════════════════════════════════════════════

  @Bean
  ActionDefinition moveTokenAction() {
    return new ActionDefinition(
        RemediationActionType.MODIFY_TOKEN,
        "move_token",
        "Move the token to another element. High risk; always needs approval. "
            + "Params: instanceId (UUID), fromElementInstanceKey (long), "
            + "toElementId (string), rationale (string).",
        RiskTier.HIGH,
        Set.of("environmentId", "actorId"),
        20,
        1000,
        AgentTool.jsonSchema(
            """
            {"type":"object","properties":{
              "instanceId":{"type":"string","format":"uuid"},
              "fromElementInstanceKey":{"type":"integer"},
              "toElementId":{"type":"string"},
              "rationale":{"type":"string"}},
             "required":["instanceId","fromElementInstanceKey","toElementId"]}
            """),
        (ctx, args) -> {
          UUID instanceId = AgentTool.uuidArg(args, "instanceId");
          Long fromKey = AgentTool.longArg(args, "fromElementInstanceKey");
          String toElementId = AgentTool.strArg(args, "toElementId", null);
          if (instanceId == null
              || fromKey == null
              || toElementId == null
              || toElementId.isBlank()) {
            return AgentTool.ToolResult.error(
                "MISSING_ARGS: instanceId, fromElementInstanceKey, toElementId");
          }
          ctx.requireInScope(instanceId);
          String rationale = AgentTool.strArg(args, "rationale", "self-healing move token");
          try {
            instanceCommands.moveToken(
                ctx.environmentId(),
                instanceId,
                new MoveTokenRequest(
                    fromKey, null, toElementId, Boolean.FALSE, padNote(rationale), Boolean.TRUE),
                null);
            return AgentTool.ToolResult.ok(
                Map.of(
                    "instanceId",
                    instanceId.toString(),
                    "toElementId",
                    toElementId,
                    "status",
                    "moved"),
                null);
          } catch (RuntimeException ex) {
            return AgentTool.ToolResult.error("MOVE_TOKEN_FAILED: " + ex.getMessage());
          }
        });
  }

  // ═══════════════════════════════════════════════════════════
  // call_webhook (MEDIUM)
  // ═══════════════════════════════════════════════════════════

  @Bean
  ActionDefinition callWebhookAction() {
    return new ActionDefinition(
        RemediationActionType.CUSTOM_WEBHOOK,
        "call_webhook",
        "Call a pre-registered webhook. Provide webhookId only, never a URL. "
            + "Params: webhookId (string, required), payload (object, optional).",
        RiskTier.MEDIUM,
        Set.of("environmentId", "actorId", "url"),
        15,
        1000,
        AgentTool.jsonSchema(
            """
            {"type":"object","properties":{
              "webhookId":{"type":"string"},
              "payload":{"type":"object"}},
             "required":["webhookId"]}
            """),
        (ctx, args) -> {
          String webhookId = AgentTool.strArg(args, "webhookId", null);
          if (webhookId == null || webhookId.isBlank()) {
            return AgentTool.ToolResult.error("WEBHOOK_ID_REQUIRED");
          }
          Map<String, Object> webhook = resolveWebhook(ctx.environmentId(), webhookId);
          if (webhook == null) {
            return AgentTool.ToolResult.error("WEBHOOK_NOT_REGISTERED: " + webhookId);
          }
          String url = String.valueOf(webhook.get("url"));
          Map<String, Object> payload = AgentTool.mapArg(args, "payload");
          try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            restTemplate.postForEntity(url, new HttpEntity<>(payload, headers), Void.class);
            return AgentTool.ToolResult.ok(
                Map.of("webhookId", webhookId, "status", "invoked"), null);
          } catch (RuntimeException ex) {
            return AgentTool.ToolResult.error("WEBHOOK_FAILED: " + ex.getMessage());
          }
        });
  }

  // ═══════════════════════════════════════════════════════════
  // helpers
  // ═══════════════════════════════════════════════════════════

  private Map<String, Object> resolveWebhook(UUID envId, String webhookId) {
    var env = envConfig.getOrCreate(envId);
    var hooks = env.getRegisteredWebhooks();
    if (hooks == null) return null;
    return hooks.stream()
        .filter(h -> webhookId.equals(String.valueOf(h.get("id"))))
        .findFirst()
        .orElse(null);
  }

  private static String padNote(String note) {
    if (note != null && note.trim().length() >= 10) return note;
    return "Self-healing: " + (note == null || note.isBlank() ? "auto-remediation" : note);
  }
}
