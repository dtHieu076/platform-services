package com.workflowplatform.core.selfhealing.pipeline.agent.tool;

import com.workflowplatform.core.selfhealing.domain.enums.RiskTier;
import com.workflowplatform.core.selfhealing.domain.enums.ToolKind;
import com.workflowplatform.core.selfhealing.repository.AgentStepRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Nén CÓ THỂ KHÔI PHỤC: đọc lại output đã bị xóa/cắt khỏi context bằng evidence ref.
 * Cho phép compaction xóa aggressive mà không mất dữ liệu thật.
 */
@Configuration
@RequiredArgsConstructor
public class EvidenceTools {

    private final AgentStepRepository steps;

    @Bean
    AgentTool readEvidence() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "read_evidence",
                        "Re-read a past tool output by ref (E<n>). Without field: lists its fields. "
                                + "With field: returns that field, paged by offset/limit.",
                        ToolKind.READ, RiskTier.LOW, Set.of(), false, 5, 4000)
                        .withSchema(AgentTool.jsonSchema("""
                                {"type":"object","properties":{
                                  "ref":{"type":"string"},"field":{"type":"string"},
                                  "offset":{"type":"integer","minimum":0},
                                  "limit":{"type":"integer","minimum":1,"maximum":200}},
                                 "required":["ref"]}
                                """)),
                (ctx, args) -> {
                    String ref = AgentTool.strArg(args, "ref", null);
                    if (ref == null)
                        return AgentTool.ToolResult.error("REF_REQUIRED");

                    var step = steps.findFirstBySessionIdAndEvidenceRef(ctx.session().getId(), ref)
                            .orElse(null);
                    if (step == null)
                        return AgentTool.ToolResult.error("UNKNOWN_REF");

                    // F8: session trước migration có toolResultJson = {_cleared: true, ...} và
                    // toolResultFullJson = null. Trả available=false thay vì để model hiểu
                    // _cleared là data thật.
                    Map<String, Object> data = step.getToolResultFullJson();
                    if (data == null) {
                        data = step.getToolResultJson();
                        if (data != null && Boolean.TRUE.equals(data.get("_cleared"))) {
                            return AgentTool.ToolResult.ok(
                                    Map.of("ref", ref,
                                            "available", false,
                                            "reason", "PRE_MIGRATION_OR_EVICTED"),
                                    null);
                        }
                    }
                    if (data == null)
                        data = Map.of();

                    String field = AgentTool.strArg(args, "field", null);
                    if (field == null) {
                        List<Map<String, Object>> fields = new ArrayList<>();
                        data.forEach((k, v) -> fields.add(Map.of(
                                "name", k, "type", typeOf(v), "size", sizeOf(v))));
                        return AgentTool.ToolResult.ok(Map.of("ref", ref, "fields", fields), null);
                    }
                    Object v = data.get(field);
                    int offset = Math.max(0, AgentTool.intArg(args, "offset", 0));
                    int limit = Math.min(Math.max(1, AgentTool.intArg(args, "limit", 20)), 200);
                    if (v instanceof List<?> l) {
                        return AgentTool.ToolResult.ok(Map.of(
                                "ref", ref, "field", field, "total", l.size(),
                                "offset", offset, "items",
                                l.stream().skip(offset).limit(limit).toList()), null);
                    }
                    if (v instanceof String s) {
                        int from = Math.min(offset, s.length());
                        int to = Math.min(s.length(), from + limit * 40);
                        return AgentTool.ToolResult.ok(Map.of(
                                "ref", ref, "field", field, "total", s.length(),
                                "offset", from, "text", s.substring(from, to)), null);
                    }
                    return AgentTool.ToolResult.ok(Map.of("ref", ref, "field", field,
                            "value", v == null ? "null" : v), null);
                });
    }

    private static String typeOf(Object v) {
        return v instanceof List ? "list"
                : v instanceof Map ? "map"
                        : v instanceof String ? "string" : "scalar";
    }

    private static int sizeOf(Object v) {
        return v instanceof List<?> l ? l.size()
                : v instanceof Map<?, ?> m ? m.size()
                        : v instanceof String s ? s.length() : 1;
    }
}