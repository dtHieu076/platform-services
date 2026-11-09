package com.workflowplatform.core.selfhealing.pipeline.agent.tool;

import com.workflowplatform.core.incident.dto.IncidentContracts.ResolveIncidentRequest;
import com.workflowplatform.core.incident.dto.IncidentContracts.RetryIncidentRequest;
import com.workflowplatform.core.incident.repository.IncidentRepository;
import com.workflowplatform.core.incident.service.IncidentService;
import com.workflowplatform.core.processinstance.dto.request.*;
import com.workflowplatform.core.processinstance.service.ProcessInstanceCommandService;
import com.workflowplatform.core.selfhealing.domain.enums.RemediationActionType;
import com.workflowplatform.core.selfhealing.domain.enums.RiskTier;
import com.workflowplatform.core.selfhealing.domain.enums.ToolKind;
import com.workflowplatform.core.selfhealing.service.SelfHealingEnvironmentConfigService;
import java.time.Duration;
import java.util.*;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestTemplate;

@Configuration
public class WriteTools {

    private final IncidentRepository incidents;
    private final IncidentService incidentService;
    private final ProcessInstanceCommandService instanceCommands;
    private final SelfHealingEnvironmentConfigService envConfig;
    private final RestTemplate restTemplate;

    public WriteTools(IncidentRepository incidents,
            IncidentService incidentService,
                    ProcessInstanceCommandService instanceCommands,
            SelfHealingEnvironmentConfigService envConfig,
            RestTemplateBuilder restTemplateBuilder) {
        this.incidents = incidents;
        this.incidentService = incidentService;
        this.instanceCommands = instanceCommands;
        this.envConfig = envConfig;
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(15))
                .build();
    }

    // ── retry_incident (LOW) ──
    @Bean
    AgentTool retryIncident() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "retry_incident",
                        "Retry open incidents (transient errors: 3rd party down, timeout). With instanceId retries one instance, otherwise the whole scope.",
                                ToolKind.WRITE, RiskTier.LOW,
                        Set.of("environmentId", "actorId"), false, 30, 3000,
                        RemediationActionType.RETRY)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "instanceId", Map.of(
                                                        "type", "string",
                                                "format", "uuid",
                                                "nullable", true),
                                        "rationale", Map.of("type", "string"))))),
                (ctx, args) -> {
                    UUID single = AgentTool.uuidArg(args, "instanceId");
                    List<UUID> targetInstances = single != null
                            ? List.of(single)
                            : new ArrayList<>(ctx.scope().affectedInstanceIds());
                    if (single != null)
                        ctx.requireInScope(single);

                    if (targetInstances.isEmpty()) {
                        return AgentTool.ToolResult.error("EMPTY_SCOPE: failure has no affected instances");
                    }

                    String rationale = AgentTool.strArg(args, "rationale", "self-healing retry");
                    List<Map<String, Object>> results = new ArrayList<>();
                    int retried = 0;
                    for (UUID instanceId : targetInstances) {
                        var openIncidents = incidents.findByProcessInstanceIdAndStatus(instanceId, "open");
                        if (openIncidents.isEmpty()) {
                            results.add(Map.of("instanceId", instanceId.toString(),
                                    "status", "no_open_incident"));
                            continue;
                        }
                        UUID incidentId = openIncidents.get(0).getId();
                        try {
                            incidentService.retry(ctx.environmentId(), incidentId,
                                            new RetryIncidentRequest(padNote(rationale)), null);
                            retried++;
                            results.add(Map.of("instanceId", instanceId.toString(),
                                    "incidentId", incidentId.toString(), "status", "retried"));
                        } catch (RuntimeException ex) {
                            results.add(Map.of("instanceId", instanceId.toString(),
                                    "incidentId", incidentId.toString(), "status", "failed",
                                    "error", String.valueOf(ex.getMessage())));
                        }
                    }
                    return AgentTool.ToolResult.ok(
                            Map.of("retried", retried, "total", targetInstances.size(), "details", results),
                            null);
                });
    }

    // ── update_variable (MEDIUM) ──
    @Bean
    AgentTool updateVariable() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "update_variable",
                        "Update one variable of an instance (wrong value/type). Resolves its open incident.",
                                ToolKind.WRITE, RiskTier.MEDIUM,
                        Set.of("environmentId", "actorId"), false, 20, 2000,
                        RemediationActionType.RESOLVE_WITH_VARIABLE)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "instanceId", Map.of("type", "string", "format", "uuid"),
                                        "variableName", Map.of("type", "string"),
                                        "value", Map.of(),
                                        "rationale", Map.of("type", "string")),
                                "required", List.of("instanceId", "variableName")))),
                (ctx, args) -> {
                    UUID instanceId = AgentTool.uuidArg(args, "instanceId");
                    if (instanceId == null)
                        return AgentTool.ToolResult.error("INSTANCE_ID_REQUIRED");
                    ctx.requireInScope(instanceId);

                    String variableName = AgentTool.strArg(args, "variableName", null);
                    if (variableName == null || variableName.isBlank()) {
                        return AgentTool.ToolResult.error("VARIABLE_NAME_REQUIRED");
                    }
                    Object value = args.get("value");
                    String rationale = AgentTool.strArg(args, "rationale", "self-healing update variable");

                    try {
                        instanceCommands.updateVariable(ctx.environmentId(), instanceId,
                                new UpdateVariableRequest(variableName, value, null,
                                        padNote(rationale), Boolean.TRUE),
                                null);

                        UUID resolvedIncident = null;
                        var openIncidents = incidents.findByProcessInstanceIdAndStatus(instanceId, "open");
                        if (!openIncidents.isEmpty()) {
                            resolvedIncident = openIncidents.get(0).getId();
                            try {
                                incidentService.resolve(ctx.environmentId(), resolvedIncident,
                                                new ResolveIncidentRequest(padNote("resolved by variable update")),
                                        null);
                            } catch (RuntimeException ignored) {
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
                        return AgentTool.ToolResult.error("UPDATE_VARIABLE_FAILED: " + ex.getMessage());
                    }
                });
    }

    // ── terminate_instance (HIGH) ──
    @Bean
    AgentTool terminateInstance() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "terminate_instance",
                        "Terminate one process instance. Irreversible; always needs approval.",
                                ToolKind.WRITE, RiskTier.HIGH,
                        Set.of("environmentId", "actorId"), false, 20, 1000,
                        RemediationActionType.CANCEL_INSTANCE)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "instanceId", Map.of("type", "string", "format", "uuid"),
                                        "rationale", Map.of("type", "string")),
                                "required", List.of("instanceId")))),
                (ctx, args) -> {
                    UUID instanceId = AgentTool.uuidArg(args, "instanceId");
                    if (instanceId == null)
                        return AgentTool.ToolResult.error("INSTANCE_ID_REQUIRED");
                    ctx.requireInScope(instanceId);
                    String rationale = AgentTool.strArg(args, "rationale", "self-healing terminate");
                    try {
                        instanceCommands.terminate(ctx.environmentId(), instanceId,
                                new TerminateProcessInstanceRequest(padNote(rationale),
                                        Boolean.FALSE, Boolean.TRUE),
                                null);
                        return AgentTool.ToolResult.ok(
                                Map.of("instanceId", instanceId.toString(), "status", "terminated"), null);
                    } catch (RuntimeException ex) {
                        return AgentTool.ToolResult.error("TERMINATE_FAILED: " + ex.getMessage());
                    }
                });
    }

    // ── move_token (HIGH) ──
    @Bean
    AgentTool moveToken() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "move_token",
                        "Move the token to another element. High risk; always needs approval.",
                                ToolKind.WRITE, RiskTier.HIGH,
                        Set.of("environmentId", "actorId"), false, 20, 1000,
                        RemediationActionType.MODIFY_TOKEN)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "instanceId", Map.of("type", "string", "format", "uuid"),
                                        "fromElementInstanceKey", Map.of("type", "integer"),
                                        "toElementId", Map.of("type", "string"),
                                        "rationale", Map.of("type", "string")),
                                "required", List.of("instanceId", "fromElementInstanceKey", "toElementId")))),
                (ctx, args) -> {
                    UUID instanceId = AgentTool.uuidArg(args, "instanceId");
                    Long fromKey = AgentTool.longArg(args, "fromElementInstanceKey");
                    String toElementId = AgentTool.strArg(args, "toElementId", null);
                    if (instanceId == null || fromKey == null
                            || toElementId == null || toElementId.isBlank()) {
                        return AgentTool.ToolResult.error(
                                "MISSING_ARGS: instanceId, fromElementInstanceKey, toElementId");
                    }
                    ctx.requireInScope(instanceId);
                    String rationale = AgentTool.strArg(args, "rationale", "self-healing move token");
                    try {
                        instanceCommands.moveToken(ctx.environmentId(), instanceId,
                                new MoveTokenRequest(fromKey, null, toElementId, Boolean.FALSE,
                                        padNote(rationale), Boolean.TRUE),
                                null);
                        return AgentTool.ToolResult.ok(
                                Map.of("instanceId", instanceId.toString(),
                                        "toElementId", toElementId, "status", "moved"),
                                null);
                    } catch (RuntimeException ex) {
                        return AgentTool.ToolResult.error("MOVE_TOKEN_FAILED: " + ex.getMessage());
                    }
                });
    }

    // ── call_webhook (MEDIUM) ──
    @Bean
    AgentTool callWebhook() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "call_webhook",
                        "Call a pre-registered webhook. Provide webhookId only, never a URL.",
                                ToolKind.WRITE, RiskTier.MEDIUM,
                        Set.of("environmentId", "actorId", "url"), false, 15, 1000,
                        RemediationActionType.CUSTOM_WEBHOOK)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "webhookId", Map.of("type", "string"),
                                        "payload", Map.of("type", "object")),
                                "required", List.of("webhookId")))),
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

    private Map<String, Object> resolveWebhook(UUID envId, String webhookId) {
        var env = envConfig.getOrCreate(envId);
        var hooks = env.getRegisteredWebhooks();
        if (hooks == null)
            return null;
        return hooks.stream()
                .filter(h -> webhookId.equals(String.valueOf(h.get("id"))))
                .findFirst().orElse(null);
    }

    private static String padNote(String note) {
        if (note != null && note.trim().length() >= 10)
            return note;
        return "Self-healing: " + (note == null || note.isBlank() ? "auto-remediation" : note);
    }
}