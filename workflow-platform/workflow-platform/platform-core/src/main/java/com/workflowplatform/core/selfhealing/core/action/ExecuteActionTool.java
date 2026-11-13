package com.workflowplatform.core.selfhealing.core.action;

import com.workflowplatform.core.selfhealing.core.tool.AgentTool;
import com.workflowplatform.core.selfhealing.domain.agent.enums.RiskTier;
import com.workflowplatform.core.selfhealing.domain.agent.enums.ToolKind;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Tool WRITE duy nhất mà LLM thấy. Dispatch tới {@link ActionDefinition} theo {@code actionType}.
 *
 * <p>Số tool WRITE từ 5 (hôm nay) → 1 — và giữ nguyên 1 dù có 5, 50 hay 500 action.
 *
 * <p><b>Hai đường thực thi action:</b>
 *
 * <ul>
 *   <li>Agent path: {@code AgentRunner} → {@code RemediationOrchestrator.submit(actionId, params)}
 *       → {@code executeRun} → {@code ActionRegistry.get(type).exec()}.
 *   <li>Manual path: API {@code executeManual} → {@code approveAndExecute} → {@code executeRun} →
 *       tương tự agent path.
 * </ul>
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class ExecuteActionTool {

  private final ActionRegistry actions;

  @Bean
  AgentTool executeAction() {
    List<ActionDefinition> all = actions.all();

    // Description động — liệt kê mọi action + risk + tóm tắt param.
    // Khi thêm ActionDefinition bean, description tự cập nhật.
    StringBuilder desc =
        new StringBuilder(
            "Execute a remediation action. Provide actionType + params + rationale.\n"
                + "Available actions:\n");
    for (ActionDefinition a : all) {
      desc.append("- ")
          .append(a.id())
          .append(" [")
          .append(a.risk())
          .append("]: ")
          .append(a.description())
          .append("\n");
    }
    desc.append("If action params are unclear, inspect the action's description above.");

    String actionIdList = all.isEmpty() ? "(none registered)" : actions.idList();

    Map<String, Object> schema = new LinkedHashMap<>();
    schema.put("type", "object");
    schema.put(
        "properties",
        Map.of(
            "actionType", Map.of("type", "string", "description", "One of: " + actionIdList),
            "params",
                Map.of(
                    "type", "object",
                    "description", "Action-specific params — see action description."),
            "rationale",
                Map.of(
                    "type", "string",
                    "description", "Why this action is safe and appropriate now.")));
    schema.put("required", List.of("actionType"));

    return new AgentTool.SimpleTool(
        AgentTool.ToolSpec.of(
                "execute_action",
                desc.toString(),
                ToolKind.WRITE,
                RiskTier.MEDIUM, // envelope — risk thật ở ActionDefinition.risk()
                Set.of("environmentId", "actorId"),
                false,
                30,
                3000,
                null) // actionType do LLM truyền, không cố định
            .withSchema(AgentTool.json(schema)),
        (ctx, args) -> {
          String actionId = AgentTool.strArg(args, "actionType", null);
          if (actionId == null || actionId.isBlank()) {
            return AgentTool.ToolResult.error("ACTION_TYPE_REQUIRED");
          }

          ActionDefinition def = actions.getById(actionId).orElse(null);
          if (def == null) {
            return AgentTool.ToolResult.error(
                "UNKNOWN_ACTION: " + actionId + " (valid: " + actionIdList + ")");
          }

          Map<String, Object> params = AgentTool.mapArg(args, "params");
          return def.exec().run(ctx, params);
        });
  }
}
