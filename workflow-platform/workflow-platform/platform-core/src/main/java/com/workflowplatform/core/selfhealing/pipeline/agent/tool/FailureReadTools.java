package com.workflowplatform.core.selfhealing.pipeline.agent.tool;

import com.workflowplatform.core.selfhealing.domain.enums.*;
import com.workflowplatform.core.selfhealing.domain.vo.Finding;
import com.workflowplatform.core.selfhealing.integration.statbucket.StatBucketSourcePort;
import com.workflowplatform.core.selfhealing.pipeline.agent.criteria.CriteriaLibrary;
import com.workflowplatform.core.selfhealing.pipeline.agent.memory.CaseMemory;
import com.workflowplatform.core.selfhealing.pipeline.context.FindingAnalyzer;
import com.workflowplatform.core.selfhealing.repository.ChangeEventRepository;
import com.workflowplatform.core.selfhealing.repository.FailureInstanceRepository;
import com.workflowplatform.core.selfhealing.repository.FailureRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FailureReadTools {

    private final FailureRepository failures;
    private final FailureInstanceRepository instances;
    private final ChangeEventRepository changeEvents;
    private final StatBucketSourcePort statBuckets;
    private final FindingAnalyzer analyzer;
    private final CriteriaLibrary criteria;
    private final CaseMemory memory;

    public FailureReadTools(FailureRepository failures,
            FailureInstanceRepository instances,
            ChangeEventRepository changeEvents,
            StatBucketSourcePort statBuckets,
            FindingAnalyzer analyzer,
            CriteriaLibrary criteria,
            CaseMemory memory) {
        this.failures = failures;
        this.instances = instances;
        this.changeEvents = changeEvents;
        this.statBuckets = statBuckets;
        this.analyzer = analyzer;
        this.criteria = criteria;
        this.memory = memory;
    }

    // ── get_failure_overview ──
    @Bean
    AgentTool getFailureOverview() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "get_failure_overview",
                        "Tóm tắt failure hiện tại: type, severity, fingerprint, số instance bị ảnh hưởng, "
                                + "element, jobType, error message. Gọi đầu tiên.",
                        ToolKind.READ, RiskTier.LOW, Set.of(), false, 5, 3000)
                        .withSchema(AgentTool.json(Map.of("type", "object", "properties", Map.of()))),
                (ctx, args) -> {
                    var f = ctx.failure();
                    Map<String, Object> out = new LinkedHashMap<>();
                    out.put("id", f.getId().toString());
                    out.put("type", String.valueOf(f.getType()));
                    out.put("severity", String.valueOf(f.getSeverity()));
                    out.put("fingerprint", f.getFingerprint());
                    out.put("status", String.valueOf(f.getStatus()));
                    out.put("affectedCount", f.getAffectedInstanceCount());
                    out.put("elementId", String.valueOf(f.getElementId()));
                    out.put("jobType", String.valueOf(f.getJobType()));
                    out.put("errorCode", String.valueOf(f.getErrorCode()));
                    out.put("message", String.valueOf(f.getNormalizedMessage()));
                    out.put("detectedAt", f.getDetectedAt() == null ? null : f.getDetectedAt().toString());
                    return AgentTool.ToolResult.ok(out, null);
                });
    }

    // ── list_affected_instances ──
    @Bean
    AgentTool listAffectedInstances() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "list_affected_instances",
                        "Liệt kê các instance bị ảnh hưởng. Dùng để hiểu blast radius và chọn canary.",
                        ToolKind.READ, RiskTier.LOW, Set.of(), false, 10, 5000)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "limit", Map.of("type", "integer", "minimum", 1, "maximum", 100),
                                        "cursor", Map.of("type", "integer", "minimum", 0))))),
                (ctx, args) -> {
                    int limit = Math.min(AgentTool.intArg(args, "limit", 20), 100);
                    int cursor = Math.max(0, AgentTool.intArg(args, "cursor", 0));
                    var ids = ctx.failure().getAffectedInstanceIds();
                    if (ids == null || ids.isEmpty()) {
                        return AgentTool.ToolResult.ok(Map.of("instances", List.of(), "total", 0), null);
                    }
                    var page = ids.stream().skip(cursor).limit(limit).toList();
                    return AgentTool.ToolResult.ok(
                            Map.of("instances", page.stream().map(UUID::toString).toList(),
                                    "total", ids.size(),
                                    "cursor", cursor + page.size(),
                                    "hasMore", cursor + page.size() < ids.size()),
                            null);
                });
    }

    // ── list_recent_changes ──
    @Bean
    AgentTool listRecentChanges() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "list_recent_changes",
                        "Các change event (deploy/config/secret) trong cửa sổ trước failure. Lọc theo env.",
                        ToolKind.READ, RiskTier.LOW, Set.of("environmentId"), false, 10, 5000)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "windowMinutes", Map.of("type", "integer", "minimum", 1, "maximum", 1440))))),
                (ctx, args) -> {
                    int window = Math.min(AgentTool.intArg(args, "windowMinutes", 60), 1440);
                    Instant detected = ctx.failure().getDetectedAt() == null
                            ? ctx.now()
                            : ctx.failure().getDetectedAt();
                    Instant since = detected.minus(Duration.ofMinutes(window));
                    var events = changeEvents.findByChangedAtBetweenOrderByChangedAtAsc(since, ctx.now());
                    var filtered = events.stream()
                            .filter(e -> e.getEnvironmentId() == null
                                    || ctx.environmentId().equals(e.getEnvironmentId()))
                            .limit(20)
                            .map(e -> Map.<String, Object>of(
                                    "eventType", String.valueOf(e.getEventType()),
                                    "targetId", String.valueOf(e.getTargetId()),
                                    "targetType", String.valueOf(e.getTargetType()),
                                    "changedAt", String.valueOf(e.getChangedAt()),
                                    "actorId", e.getActorId() == null ? "system" : e.getActorId().toString()))
                            .toList();
                    return AgentTool.ToolResult.ok(
                            Map.of("since", since.toString(), "count", filtered.size(),
                                    "events", filtered),
                            null);
                });
    }

    // ── get_performance_baseline ──
    @Bean
    AgentTool getPerformanceBaseline() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "get_performance_baseline",
                        "Baseline hiệu năng (p50/p95/p99) của element. Dùng khi nghi ngờ stuck/latency.",
                        ToolKind.READ, RiskTier.LOW, Set.of(), false, 10, 2000)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "pdId", Map.of("type", "string", "format", "uuid"),
                                        "elementId", Map.of("type", "string"),
                                        "jobType", Map.of("type", "string"))))),
                (ctx, args) -> {
                    UUID pdId = AgentTool.uuidArg(args, "pdId");
                    if (pdId == null)
                        pdId = ctx.failure().getProcessDefinitionId();
                    String elementId = AgentTool.strArg(args, "elementId", ctx.failure().getElementId());
                    String jobType = AgentTool.strArg(args, "jobType", ctx.failure().getJobType());
                    if (pdId == null || elementId == null || jobType == null) {
                        return AgentTool.ToolResult.error("MISSING_ARGS: need pdId, elementId, jobType");
                    }
                    var baseline = statBuckets.findLatestBaseline(pdId, elementId, jobType);
                    if (baseline.isEmpty()) {
                        return AgentTool.ToolResult.ok(
                                Map.of("available", false, "reason", "no_baseline_data"), null);
                    }
                    var b = baseline.get();
                    return AgentTool.ToolResult.ok(Map.of(
                            "available", true,
                            "p50Ms", b.p50Ms() == null ? 0 : b.p50Ms(),
                            "p95Ms", b.p95Ms() == null ? 0 : b.p95Ms(),
                            "p99Ms", b.p99Ms() == null ? 0 : b.p99Ms(),
                            "avgMs", b.avgMs() == null ? 0 : b.avgMs(),
                            "totalJobs", b.totalJobs(),
                            "failedJobs", b.failedJobs(),
                            "bucketStart", String.valueOf(b.bucketStart())), null);
                });
    }

    // ── search_similar_cases ──
    @Bean
    AgentTool searchSimilarCases() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "search_similar_cases",
                        "Tìm các phiên agent/failure tương tự đã RESOLVED_VERIFIED trong quá khứ.",
                        ToolKind.READ, RiskTier.LOW, Set.of("environmentId"), false, 10, 5000)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "limit", Map.of("type", "integer", "minimum", 1, "maximum", 10))))),
                (ctx, args) -> {
                    int limit = Math.min(AgentTool.intArg(args, "limit", 5), 10);
                    var cases = memory.searchSimilar(
                            ctx.environmentId(),
                            ctx.failure().getFingerprint(),
                            ctx.failure().getProcessDefinitionId(),
                            ctx.failure().getElementId(),
                            limit);
                    return AgentTool.ToolResult.ok(Map.of("cases", cases), null);
                });
    }

    // ── run_analyzer ──
    @Bean
    AgentTool runAnalyzer() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "run_analyzer",
                        "Chạy 1 analyzer cụ thể để sinh finding.",
                        ToolKind.READ, RiskTier.LOW, Set.of(), false, 15, 5000)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "analyzer", Map.of("type", "string", "enum",
                                                List.of("TYPE_DRIFT", "CHANGE_CORRELATION", "RETRY_PATTERN",
                                                        "SILENCE_SIGNAL", "BLAST_RADIUS"))),
                                "required", List.of("analyzer")))),
                (ctx, args) -> {
                    String name = AgentTool.strArg(args, "analyzer", null);
                    if (name == null)
                        return AgentTool.ToolResult.error("ANALYZER_REQUIRED");
                    EvidenceGroup group;
                    try {
                        group = EvidenceGroup.valueOf(name.toUpperCase(Locale.ROOT));
                    } catch (IllegalArgumentException ex) {
                        return AgentTool.ToolResult.error("UNKNOWN_ANALYZER: " + name);
                    }
                    List<Finding> findings;
                    try {
                        findings = analyzer.analyze(ctx.failure(), Set.of(group));
                    } catch (RuntimeException ex) {
                        return AgentTool.ToolResult.error("ANALYZER_FAILED: " + ex.getMessage());
                    }
                    var mapped = findings.stream()
                            .map(f -> Map.<String, Object>of(
                                    "evidenceId", f.evidenceId(),
                                    "group", String.valueOf(f.group()),
                                    "content", f.content(),
                                    "dataRef", String.valueOf(f.dataRef()),
                                    "confidence", f.confidence() == null ? 0.0 : f.confidence()))
                            .toList();
                    return AgentTool.ToolResult.ok(
                            Map.of("analyzer", name, "count", mapped.size(), "findings", mapped), null);
                });
    }

    // ── check_success_criteria ──
    @Bean
    AgentTool checkSuccessCriteria() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "check_success_criteria",
                        "Chấm tiêu chí thành công trên dữ liệu thật. Trả PASS/FAIL/UNKNOWN (UNKNOWN ≠ PASS). "
                                + "PHẢI gọi SAU hành động ghi cuối.",
                        ToolKind.READ, RiskTier.LOW, Set.of(), false, 15, 5000)
                        .withSchema(AgentTool.json(Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "criteria", Map.of(
                                                "type", "array",
                                                "minItems", 1,
                                                "items", Map.of(
                                                        "type", "object",
                                                        "properties", Map.of(
                                                                "type", Map.of("type", "string", "enum", List.of(
                                                                        "INCIDENT_CLOSED", "ELEMENT_PROGRESSED", "JOB_COMPLETED",
                                                                        "INSTANCE_FINISHED", "NO_RECURRENCE", "WORKER_HEALTHY")),
                                                                "args", Map.of("type", "object")),
                                                        "required", List.of("type")))),
                                "required", List.of("criteria")))),
                (ctx, args) -> {
                    List<Map<String, Object>> specs = AgentTool.listMapArg(args, "criteria");
                    if (specs.isEmpty()) {
                        return AgentTool.ToolResult.error(
                                "CRITERIA_REQUIRED: provide at least one criterion");
                    }
                    List<CriteriaLibrary.CriterionResult> results = criteria.grade(specs, ctx.failure());
                    var mapped = results.stream()
                            .map(r -> Map.<String, Object>of(
                                    "type", r.type(),
                                    "args", r.args(),
                                    "outcome", r.outcome().name(),
                                    "data", r.data()))
                            .toList();
                    boolean allPass = results.stream()
                            .allMatch(r -> r.outcome() == CriteriaLibrary.Outcome.PASS);
                    return AgentTool.ToolResult.ok(
                            Map.of("results", mapped, "allPass", allPass), null);
                });
    }
}