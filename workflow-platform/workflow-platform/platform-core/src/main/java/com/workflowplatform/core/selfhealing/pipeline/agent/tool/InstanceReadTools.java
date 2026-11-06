package com.workflowplatform.core.selfhealing.pipeline.agent.tool;

import com.workflowplatform.core.incident.repository.IncidentRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.processinstance.integration.adapter.BpmnElementNameResolver;
import com.workflowplatform.core.selfhealing.domain.enums.RiskTier;
import com.workflowplatform.core.selfhealing.domain.enums.ToolKind;
import com.workflowplatform.core.selfhealing.integration.processinstance.ProcessInstanceStateSourcePort;
import java.util.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InstanceReadTools {

    private final ProcessInstanceStateSourcePort instanceStates;
    private final IncidentRepository incidents;
    private final ProcessDefinitionRepository processDefinitions;
    private final BpmnElementNameResolver bpmnResolver;

    public InstanceReadTools(ProcessInstanceStateSourcePort instanceStates,
            IncidentRepository incidents,
            ProcessDefinitionRepository processDefinitions,
            BpmnElementNameResolver bpmnResolver) {
        this.instanceStates = instanceStates;
        this.incidents = incidents;
        this.processDefinitions = processDefinitions;
        this.bpmnResolver = bpmnResolver;
    }

    @Bean
    AgentTool getInstanceState() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "get_instance_state",
                        "Trạng thái 1 instance: status, active elements, incidents đang open.",
                        ToolKind.READ, RiskTier.LOW, Set.of(), false, 10, 3000)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of("instanceId", Map.of("type", "string", "format", "uuid")),
                                "required", List.of("instanceId")))),
                (ctx, args) -> {
                    UUID instanceId = AgentTool.uuidArg(args, "instanceId");
                    if (instanceId == null)
                        return AgentTool.ToolResult.error("INSTANCE_ID_REQUIRED");
                    ctx.requireInScope(instanceId);

                    var snapshot = instanceStates.getInstance(instanceId).orElse(null);
                    if (snapshot == null) {
                        return AgentTool.ToolResult.ok(
                                Map.of("instanceId", instanceId.toString(), "exists", false), null);
                    }
                    var active = instanceStates.getActiveElements(instanceId);
                    var openIncidents = incidents.findByProcessInstanceIdAndStatus(instanceId, "open");

                    return AgentTool.ToolResult.ok(Map.of(
                            "instanceId", instanceId.toString(),
                            "exists", true,
                            "status", String.valueOf(snapshot.status()),
                            "processDefinitionId", snapshot.processDefinitionId() == null
                                    ? "null"
                                    : snapshot.processDefinitionId().toString(),
                            "processVersion", snapshot.processDefinitionVersion() == null
                                    ? 0
                                    : snapshot.processDefinitionVersion(),
                            "startTime", String.valueOf(snapshot.startTime()),
                            "endTime", String.valueOf(snapshot.endTime()),
                            "activeElements", active.stream().map(a -> Map.<String, Object>of(
                                    "elementInstanceKey", a.elementInstanceKey(),
                                    "elementId", String.valueOf(a.elementId()),
                                    "elementType", String.valueOf(a.elementType()),
                                    "state", String.valueOf(a.state()),
                                    "activatedAt", String.valueOf(a.activatedAt()))).toList(),
                            "openIncidents", openIncidents.stream().map(i -> Map.<String, Object>of(
                                    "id", i.getId().toString(),
                                    "type", String.valueOf(i.getIncidentType()),
                                    "message", String.valueOf(i.getIncidentMessage()))).toList()),
                            null);
                });
    }

    @Bean
    AgentTool getInstanceVariables() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "get_instance_variables",
                        "Đọc biến của instance tại thời điểm failure. Giá trị lớn bị truncate.",
                        ToolKind.READ, RiskTier.LOW, Set.of(), false, 10, 5000)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "instanceId", Map.of("type", "string", "format", "uuid"),
                                        "names", Map.of("type", "array", "items", Map.of("type", "string"))),
                                "required", List.of("instanceId")))),
                (ctx, args) -> {
                    UUID instanceId = AgentTool.uuidArg(args, "instanceId");
                    if (instanceId == null)
                        return AgentTool.ToolResult.error("INSTANCE_ID_REQUIRED");
                    ctx.requireInScope(instanceId);

                    var vars = instanceStates.getVariablesAt(instanceId, ctx.failure().getDetectedAt());
                    List<String> names = AgentTool.listArg(args, "names");
                    Map<String, Object> filtered = new LinkedHashMap<>();
                    for (var e : vars.entrySet()) {
                        if (names.isEmpty() || names.contains(e.getKey())) {
                            filtered.put(e.getKey(), summarizeValue(e.getValue()));
                        }
                    }
                    return AgentTool.ToolResult.ok(
                            Map.of("instanceId", instanceId.toString(), "variables", filtered), null);
                });
    }

    @Bean
    AgentTool getBpmnElement() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "get_bpmn_element",
                        "Mô tả element trong BPMN (tên, process name).",
                        ToolKind.READ, RiskTier.LOW, Set.of(), false, 10, 3000)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "pdId", Map.of("type", "string", "format", "uuid"),
                                        "version", Map.of("type", "integer"),
                                        "elementId", Map.of("type", "string"))))),
                (ctx, args) -> {
                    UUID pdId = AgentTool.uuidArg(args, "pdId");
                    if (pdId == null)
                        pdId = ctx.failure().getProcessDefinitionId();
                    Integer version = args.get("version") instanceof Number n
                            ? n.intValue()
                            : ctx.failure().getProcessDefinitionVersion();
                    String elementId = AgentTool.strArg(args, "elementId",
                            ctx.failure().getElementId());
                    if (pdId == null || version == null || elementId == null) {
                        return AgentTool.ToolResult.error("MISSING_ARGS: pdId/version/elementId");
                    }
                    Map<String, Object> out = new LinkedHashMap<>();
                    out.put("processDefinitionId", pdId.toString());
                    out.put("version", version);
                    out.put("elementId", elementId);
                    try {
                        String name = bpmnResolver.nameOf(pdId, version, elementId);
                        out.put("name", name == null ? elementId : name);
                    } catch (RuntimeException ex) {
                        out.put("name", elementId);
                    }
                    try {
                        var pd = processDefinitions.findById(pdId).orElse(null);
                        if (pd != null)
                            out.put("processName", pd.getName());
                    } catch (RuntimeException ignored) {
                    }
                    return AgentTool.ToolResult.ok(out, null);
                });
    }

    @Bean
    AgentTool findSuccessfulSamples() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "find_successful_samples",
                        "Tìm instance thành công gần đây cùng element/jobType để so sánh.",
                        ToolKind.READ, RiskTier.LOW, Set.of(), false, 15, 3000)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "elementId", Map.of("type", "string"),
                                        "jobType", Map.of("type", "string"),
                                        "limit", Map.of("type", "integer", "minimum", 1, "maximum", 5))))),
                (ctx, args) -> {
                    String elementId = AgentTool.strArg(args, "elementId",
                            ctx.failure().getElementId());
                    String jobType = AgentTool.strArg(args, "jobType", ctx.failure().getJobType());
                    int limit = Math.min(AgentTool.intArg(args, "limit", 3), 5);
                    if (elementId == null || jobType == null) {
                        return AgentTool.ToolResult.error("MISSING_ARGS: elementId/jobType");
                    }
                    return AgentTool.ToolResult.ok(Map.of(
                            "hint", "Chưa implement đầy đủ — production sẽ trả list instance thành công.",
                            "elementId", elementId,
                            "jobType", jobType,
                            "limit", limit), null);
                });
    }

    @Bean
    AgentTool compareVariables() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "compare_variables",
                        "So sánh SHAPE biến giữa 2 instance (thiếu/thừa key, kiểu khác, null khác). "
                                + "KHÔNG so sánh giá trị (tránh lộ PII).",
                        ToolKind.READ, RiskTier.LOW, Set.of(), false, 15, 5000)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "instanceA", Map.of("type", "string", "format", "uuid"),
                                        "instanceB", Map.of("type", "string", "format", "uuid")),
                                "required", List.of("instanceA", "instanceB")))),
                (ctx, args) -> {
                    UUID a = AgentTool.uuidArg(args, "instanceA");
                    UUID b = AgentTool.uuidArg(args, "instanceB");
                    if (a == null || b == null) {
                        return AgentTool.ToolResult.error("MISSING_ARGS: instanceA/instanceB");
                    }
                    ctx.requireInScope(a);
                    ctx.requireInScope(b);

                    var varsA = instanceStates.getVariablesAt(a, ctx.failure().getDetectedAt());
                    var varsB = instanceStates.getVariablesAt(b, ctx.failure().getDetectedAt());

                    Set<String> keys = new LinkedHashSet<>();
                    keys.addAll(varsA.keySet());
                    keys.addAll(varsB.keySet());

                    List<Map<String, Object>> diffs = new ArrayList<>();
                    for (String k : keys) {
                        boolean inA = varsA.containsKey(k);
                        boolean inB = varsB.containsKey(k);
                        if (!inA) {
                            diffs.add(Map.of("key", k, "issue", "MISSING_IN_A",
                                    "typeB", typeOf(varsB.get(k))));
                        } else if (!inB) {
                            diffs.add(Map.of("key", k, "issue", "MISSING_IN_B",
                                    "typeA", typeOf(varsA.get(k))));
                        } else if (!typeOf(varsA.get(k)).equals(typeOf(varsB.get(k)))) {
                            diffs.add(Map.of("key", k, "issue", "TYPE_MISMATCH",
                                    "typeA", typeOf(varsA.get(k)),
                                    "typeB", typeOf(varsB.get(k))));
                        } else if ((varsA.get(k) == null) != (varsB.get(k) == null)) {
                            diffs.add(Map.of("key", k, "issue", "NULL_MISMATCH"));
                        }
                    }
                    return AgentTool.ToolResult.ok(
                            Map.of("sameShape", diffs.isEmpty(), "diffCount", diffs.size(), "diffs", diffs),
                            null);
                });
    }

    private static Object summarizeValue(Object v) {
        if (v == null)
            return "null";
        if (v instanceof String s) {
            return s.length() <= 500 ? s : s.substring(0, 500) + "...[truncated]";
        }
        if (v instanceof Number || v instanceof Boolean)
            return v;
        if (v instanceof Map<?, ?> m) {
            return m.size() <= 20 ? m : "<map size=" + m.size() + ">";
        }
        if (v instanceof List<?> l) {
            return l.size() <= 20 ? l : "<list size=" + l.size() + ">";
        }
        String s = String.valueOf(v);
        return s.length() <= 500 ? s : s.substring(0, 500) + "...[truncated]";
    }

    private static String typeOf(Object v) {
        if (v == null)
            return "null";
        if (v instanceof String)
            return "string";
        if (v instanceof Number)
            return "number";
        if (v instanceof Boolean)
            return "boolean";
        if (v instanceof Map)
            return "object";
        if (v instanceof List)
            return "array";
        return v.getClass().getSimpleName();
    }
}