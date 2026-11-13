package com.workflowplatform.core.selfhealing.core.tool;

import com.workflowplatform.core.selfhealing.domain.agent.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.agent.enums.*;
import com.workflowplatform.core.selfhealing.domain.catalog.enums.*;
import com.workflowplatform.core.selfhealing.domain.incident.enums.*;
import com.workflowplatform.core.selfhealing.domain.platform.enums.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/*
Điểm duy nhất dispatch tool. Filter theo env.allowedTools + autonomy L0 (bỏ write).
Chạy read song song, dùng timeout từ spec, strip systemBoundParams trước khi execute.
*/
@Component
public class ToolRegistry {

  private final Map<String, AgentTool> byName;

  public ToolRegistry(List<AgentTool> tools) {
    this.byName =
        tools.stream()
            .collect(
                Collectors.toMap(
                    t -> t.spec().name(),
                    Function.identity(),
                    (a, b) -> a,
                    java.util.TreeMap::new));
  }

  public List<AgentTool.ToolSpec> specsFor(AgentSessionEntity session, Set<String> allowedTools) {
    return byName.values().stream()
        // READ + CONTROL luôn hiển thị; WRITE (execute_action) luôn hiển thị —
        // policy gate sẽ deny ở execute time nếu action không được phép.
        // Nhờ vậy schema ổn định, prefix cache không bị vô hiệu khi đổi allowlist.
        .filter(t ->
            session.getAutonomyLevel() != AutonomyLevel.L0 || t.spec().kind() != ToolKind.WRITE)
        .map(AgentTool::spec)
        .toList();
  }

  public AgentTool get(String name) {
    return byName.get(name);
  }

  public AgentTool.ToolSpec specOf(String name) {
    AgentTool t = byName.get(name);
    return t == null ? null : t.spec();
  }

  public List<String> names() {
    return List.copyOf(byName.keySet());
  }

  public List<AgentTool.ToolSpec> specsByName(List<String> names) {
    return names.stream().map(byName::get).filter(Objects::nonNull).map(AgentTool::spec).toList();
  }

  /**
   * "Mask, don't remove": tool set cố định, quyền bị chặn ở lúc thực thi. Giữ schema ổn định cho
   * prefix cache; chỉ chặn khi tool chạy.
   */
  public boolean isPermitted(
      AgentTool.ToolSpec spec, AgentSessionEntity session, Set<String> allowed) {
    if (spec.kind() != ToolKind.WRITE) return true;
    if (session.getAutonomyLevel() == AutonomyLevel.L0) return false;
    // execute_action là envelope — quyền THẬT do PolicyGate check theo ActionDefinition.id().
    if ("execute_action".equals(spec.name())) return true;
    return allowed == null || allowed.isEmpty() || allowed.contains(spec.name());
  }

  /** Chạy song song nhiều read tool, timeout lấy từ spec. */
  public Map<String, AgentTool.ToolResult> invokeReads(
      List<AgentTool.ToolCall> calls, AgentTool.ToolContext ctx, ExecutorService pool) {
    Map<String, CompletableFuture<AgentTool.ToolResult>> futures = new LinkedHashMap<>();
    for (AgentTool.ToolCall c : calls) {
      AgentTool t = byName.get(c.name());
      if (t == null || t.spec().kind() != ToolKind.READ) continue;
      long timeout = Math.max(1, t.spec().timeoutSeconds());
      futures.put(
          c.callId(),
          CompletableFuture.supplyAsync(() -> safeExecute(t, ctx, c.args()), pool)
              .orTimeout(timeout, TimeUnit.SECONDS));
    }
    Map<String, AgentTool.ToolResult> out = new LinkedHashMap<>();
    futures.forEach((id, f) -> {
      try {
        out.put(id, f.get(35, TimeUnit.SECONDS));
      } catch (Exception e) {
        out.put(id, AgentTool.ToolResult.error("TIMEOUT_OR_ERROR"));
      }
    });
    return out;
  }

  /** Strip systemBoundParams rồi execute, bắt lỗi thành ToolResult. */
  public AgentTool.ToolResult safeExecute(
      AgentTool t, AgentTool.ToolContext ctx, Map<String, Object> args) {
    Map<String, Object> sanitized = stripSystemBound(t.spec(), args);
    try {
      AgentTool.ToolResult r = t.execute(ctx, sanitized);
      return r == null ? AgentTool.ToolResult.error("NULL_RESULT") : r;
    } catch (IllegalStateException e) {
      return AgentTool.ToolResult.error(e.getMessage());
    } catch (Exception e) {
      return AgentTool.ToolResult.error("TOOL_FAILED: " + e.getMessage());
    }
  }

  private static Map<String, Object> stripSystemBound(
      AgentTool.ToolSpec spec, Map<String, Object> args) {
    if (args == null || args.isEmpty()) return Map.of();
    Set<String> bound = spec.systemBoundParams();
    if (bound == null || bound.isEmpty()) return args;
    Map<String, Object> out = new LinkedHashMap<>(args);
    bound.forEach(out::remove);
    return out;
  }
}
