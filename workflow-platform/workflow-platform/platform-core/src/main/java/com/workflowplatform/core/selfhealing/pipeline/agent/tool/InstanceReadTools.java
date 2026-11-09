package com.workflowplatform.core.selfhealing.pipeline.agent.tool;

import com.workflowplatform.core.incident.repository.IncidentRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.processinstance.integration.adapter.BpmnElementNameResolver;
import com.workflowplatform.core.selfhealing.domain.enums.RiskTier;
import com.workflowplatform.core.selfhealing.domain.enums.ToolKind;
import com.workflowplatform.core.selfhealing.integration.processinstance.ProcessInstanceStateSourcePort;
import lombok.RequiredArgsConstructor;
import java.util.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/*
Bao gồm: xem state instance, biến, BPMN element, so sánh biến.
*/

@Configuration
@RequiredArgsConstructor
public class InstanceReadTools {

    private final ProcessInstanceStateSourcePort instanceStates;
    private final IncidentRepository incidents;
    private final ProcessDefinitionRepository processDefinitions;
    private final BpmnElementNameResolver bpmnResolver;

    @Bean
    AgentTool inspectInstance() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "inspect_instance",
                                "Inspect one affected instance. include: state (status, active elements, open incidents), "
                                + "variables (at failure time; optional names), element (BPMN element name). Default: all.",
                        ToolKind.READ, RiskTier.LOW, Set.of(), false, 15, 5000)
                        .withSchema(AgentTool.jsonSchema(
                                """
                                        {"type":"object","properties":{
                                          "instanceId":{"type":"string"},
                                          "include":{"type":"array","items":{"type":"string","enum":["state","variables","element"]}},
                                          "names":{"type":"array","items":{"type":"string"}}},
                                         "required":["instanceId"]}
                                        """)),
                (ctx, args) -> {
                    UUID id = AgentTool.uuidArg(args, "instanceId");
                    if (id == null)
                        return AgentTool.ToolResult.error("INSTANCE_ID_REQUIRED");
                    ctx.requireInScope(id);
                    var include = AgentTool.listArg(args, "include");
                    boolean all = include.isEmpty();
                    Map<String, Object> out = new LinkedHashMap<>();
                    out.put("instanceId", id.toString());
                    if (all || include.contains("state"))
                        out.put("state", stateOf(id));
                    if (all || include.contains("variables"))
                        out.put("variables", variablesOf(ctx, id, AgentTool.listArg(args, "names")));
                    if (all || include.contains("element"))
                        out.put("element", elementOf(ctx));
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

    private Map<String, Object> stateOf(UUID id) {
        var snapshot = instanceStates.getInstance(id).orElse(null);
        if (snapshot == null)
            return Map.of("exists", false);
        var active = instanceStates.getActiveElements(id);
        var open = incidents.findByProcessInstanceIdAndStatus(id, "open");
        return Map.of(
                "exists", true,
                "status", String.valueOf(snapshot.status()),
                "activeElements", active.stream().map(a -> Map.<String, Object>of(
                        "elementInstanceKey", a.elementInstanceKey(),
                        "elementId", String.valueOf(a.elementId()),
                        "elementType", String.valueOf(a.elementType()),
                        "state", String.valueOf(a.state()))).toList(),
                "openIncidents", open.stream().map(i -> Map.<String, Object>of(
                        "id", i.getId().toString(),
                        "type", String.valueOf(i.getIncidentType()),
                        "message", String.valueOf(i.getIncidentMessage()))).toList());
    }

    private Map<String, Object> variablesOf(AgentTool.ToolContext ctx, UUID id, List<String> names) {
        var vars = instanceStates.getVariablesAt(id, ctx.failure().getDetectedAt());
        Map<String, Object> out = new LinkedHashMap<>();
        vars.forEach((k, v) -> {
            if (names.isEmpty() || names.contains(k))
                out.put(k, summarizeValue(v));
        });
        return out;
    }

    private Map<String, Object> elementOf(AgentTool.ToolContext ctx) {
        var f = ctx.failure();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("elementId", f.getElementId());
        if (f.getProcessDefinitionId() == null || f.getProcessDefinitionVersion() == null
                || f.getElementId() == null)
            return out;
        try {
            String name = bpmnResolver.nameOf(
                    f.getProcessDefinitionId(), f.getProcessDefinitionVersion(), f.getElementId());
            out.put("name", name == null ? f.getElementId() : name);
        } catch (RuntimeException ex) {
            out.put("name", f.getElementId());
        }
        try {
            processDefinitions.findById(f.getProcessDefinitionId())
                    .ifPresent(p -> out.put("processName", p.getName()));
        } catch (RuntimeException ignored) {
        }
        return out;
    }
}