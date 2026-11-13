package com.workflowplatform.core.selfhealing.core.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.selfhealing.domain.agent.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.agent.enums.RiskTier;
import com.workflowplatform.core.selfhealing.domain.agent.enums.ToolKind;
import com.workflowplatform.core.selfhealing.domain.agent.vo.AgentReport;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.incident.enums.RemediationActionType;
import java.time.Instant;
import java.util.*;

/*
Hợp đồng duy nhất cho tool layer:
 - ToolSpec: metadata + JSON schema + ledger actionType
 - ToolContext: session/failure/scope/env
 - ToolResult: data + directive
 - SimpleTool: template cho mọi tool lambda
 - arg helpers: ép kiểu tham số LLM an toàn
 - ToolCall: lời gọi tool đã được model sinh ra

Mọi tool file khác KHÔNG cần import ControlTools nữa.
*/
public interface AgentTool {

  ToolSpec spec();

  ToolResult execute(ToolContext ctx, Map<String, Object> args);

  /** Metadata mô tả tool cho LLM + policy + ledger. */
  record ToolSpec(
      String name,
      String description,
      ToolKind kind,
      RiskTier risk,
      Set<String> systemBoundParams,
      boolean supportsBatch,
      int timeoutSeconds,
      int maxResultChars,
      RemediationActionType actionType, // nullable — chỉ WRITE
      JsonNode inputSchema) { // nullable — schema JSON cho model

    public ToolSpec {
      systemBoundParams = systemBoundParams == null ? Set.of() : Set.copyOf(systemBoundParams);
    }

    /** Factory tương thích chữ ký cũ (không schema, không actionType). */
    public static ToolSpec of(
        String name,
        String description,
        ToolKind kind,
        RiskTier risk,
        Set<String> systemBoundParams,
        boolean supportsBatch,
        int timeoutSeconds,
        int maxResultChars) {
      return new ToolSpec(
          name,
          description,
          kind,
          risk,
          systemBoundParams,
          supportsBatch,
          timeoutSeconds,
          maxResultChars,
          null,
          null);
    }

    public static ToolSpec of(
        String name,
        String description,
        ToolKind kind,
        RiskTier risk,
        Set<String> systemBoundParams,
        boolean supportsBatch,
        int timeoutSeconds,
        int maxResultChars,
        RemediationActionType actionType) {
      return new ToolSpec(
          name,
          description,
          kind,
          risk,
          systemBoundParams,
          supportsBatch,
          timeoutSeconds,
          maxResultChars,
          actionType,
          null);
    }

    public ToolSpec withSchema(JsonNode schema) {
      return new ToolSpec(
          name,
          description,
          kind,
          risk,
          systemBoundParams,
          supportsBatch,
          timeoutSeconds,
          maxResultChars,
          actionType,
          schema);
    }
  }

  /** Ngữ cảnh khi tool chạy. */
  record ToolContext(
      AgentSessionEntity session,
      FailureEntity failure,
      UUID environmentId,
      Scope scope,
      Instant now,
      int nextEvidenceSeq) {

    public void requireInEnv(UUID resourceEnvId) {
      if (resourceEnvId != null && !environmentId.equals(resourceEnvId)) {
        throw new IllegalStateException("ENV_MISMATCH: resource belongs to different env");
      }
    }

    public void requireInScope(UUID instanceId) {
      if (instanceId != null
          && scope != null
          && scope.affectedInstanceIds() != null
          && !scope.affectedInstanceIds().contains(instanceId)) {
        throw new IllegalStateException("OUT_OF_SCOPE: instance not in failure affected set");
      }
    }
  }

  record Scope(Set<UUID> affectedInstanceIds) {
    public Scope {
      affectedInstanceIds =
          affectedInstanceIds == null ? Set.of() : Set.copyOf(affectedInstanceIds);
    }

    public boolean contains(UUID id) {
      return affectedInstanceIds.contains(id);
    }
  }

  /** Kết quả tool — đã redact + truncate trước khi trả LLM. */
  record ToolResult(
      String evidenceRef, Map<String, Object> data, String error, Directive directive) {

    public ToolResult {
      data = data == null ? Map.of() : Map.copyOf(data);
      directive = directive == null ? Directive.NONE : directive;
    }

    public boolean isOk() {
      return error == null;
    }

    public static ToolResult ok(Map<String, Object> data, String evidenceRef) {
      return new ToolResult(evidenceRef, data, null, Directive.NONE);
    }

    public static ToolResult error(String error) {
      return new ToolResult(null, Map.of(), error, Directive.NONE);
    }

    public static ToolResult control(Directive d) {
      return new ToolResult(null, Map.of(), null, d);
    }
  }

  /**
   * Tool điều khiển trả directive để runner xử lý. NONE là sentinel để ToolResult.directive() không
   * bao giờ null.
   */
  sealed interface Directive
      permits Directive.None,
          Directive.Wait,
          Directive.Ask,
          Directive.Note,
          Directive.Finish,
          Directive.Plan,
          Directive.PlanStepUpdate,
          Directive.AbandonPlan {

    Directive NONE = new None();

    record None() implements Directive {}

    record Wait(int seconds, String check) implements Directive {}

    record Ask(String question, List<String> options) implements Directive {
      public Ask {
        options = options == null ? List.of() : List.copyOf(options);
      }
    }

    record Note(String text) implements Directive {}

    record Finish(AgentReport report) implements Directive {
      public Finish {
        Objects.requireNonNull(report, "report");
      }
    }

    record Plan(String rationale, List<PlanStepSpec> steps) implements Directive {
      public Plan {
        steps = steps == null ? List.of() : List.copyOf(steps);
      }

      public record PlanStepSpec(
          String description, String expectedTool, Map<String, Object> expectedParams) {
        public PlanStepSpec {
          expectedParams = expectedParams == null ? Map.of() : Map.copyOf(expectedParams);
        }
      }
    }

    record PlanStepUpdate(int stepIndex, String status, String outcome, List<String> evidenceRefs)
        implements Directive {
      public PlanStepUpdate {
        evidenceRefs = evidenceRefs == null ? List.of() : List.copyOf(evidenceRefs);
      }
    }

    record AbandonPlan(String reason) implements Directive {}
  }

  /** Lời gọi tool đã được model sinh ra. */
  record ToolCall(String callId, String name, Map<String, Object> args) {
    public ToolCall {
      args = args == null ? Map.of() : Map.copyOf(args);
    }
  }

  /** Template cho tool lambda — không cần file base riêng. */
  interface Exec {
    ToolResult run(ToolContext ctx, Map<String, Object> args);
  }

  record SimpleTool(ToolSpec spec, Exec exec) implements AgentTool {
    @Override
    public ToolResult execute(ToolContext ctx, Map<String, Object> args) {
      return exec.run(ctx, args == null ? Map.of() : args);
    }
  }

  // ── arg helpers dùng chung cho mọi tool ──

  static String strArg(Map<String, Object> a, String k, String def) {
    Object v = a.get(k);
    return v == null ? def : String.valueOf(v);
  }

  static int intArg(Map<String, Object> a, String k, int def) {
    Object v = a.get(k);
    if (v instanceof Number n) return n.intValue();
    try {
      return v == null ? def : Integer.parseInt(String.valueOf(v));
    } catch (NumberFormatException e) {
      return def;
    }
  }

  static UUID uuidArg(Map<String, Object> a, String k) {
    Object v = a.get(k);
    if (v == null) return null;
    try {
      return UUID.fromString(String.valueOf(v));
    } catch (Exception e) {
      return null;
    }
  }

  static Long longArg(Map<String, Object> a, String k) {
    Object v = a.get(k);
    if (v instanceof Number n) return n.longValue();
    try {
      return v == null ? null : Long.parseLong(String.valueOf(v));
    } catch (NumberFormatException e) {
      return null;
    }
  }

  @SuppressWarnings("unchecked")
  static Map<String, Object> mapArg(Map<String, Object> a, String k) {
    Object v = a.get(k);
    return v instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
  }

  @SuppressWarnings("unchecked")
  static List<Map<String, Object>> listMapArg(Map<String, Object> a, String k) {
    Object v = a.get(k);
    if (!(v instanceof List<?> l)) return List.of();
    return l.stream().filter(x -> x instanceof Map).map(x -> (Map<String, Object>) x).toList();
  }

  static List<String> listArg(Map<String, Object> a, String k) {
    Object v = a.get(k);
    if (!(v instanceof List<?> l)) return List.of();
    return l.stream().filter(Objects::nonNull).map(String::valueOf).toList();
  }

  /** Build JsonNode từ Map/List — dùng cho khai báo inputSchema (không cần escape). */
  static JsonNode json(Object o) {
    return new ObjectMapper().valueToTree(o);
  }

  /** Parse JSON string thành JsonNode — dùng cho khai báo inputSchema. */
  static JsonNode jsonSchema(String json) {
    try {
      return new ObjectMapper().readTree(json);
    } catch (Exception e) {
      throw new IllegalArgumentException("INVALID_JSON_SCHEMA", e);
    }
  }
}
