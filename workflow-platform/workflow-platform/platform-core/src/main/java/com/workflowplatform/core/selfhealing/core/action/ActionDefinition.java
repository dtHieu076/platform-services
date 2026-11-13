package com.workflowplatform.core.selfhealing.core.action;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.selfhealing.core.tool.AgentTool;
import com.workflowplatform.core.selfhealing.domain.agent.enums.RiskTier;
import com.workflowplatform.core.selfhealing.domain.agent.enums.ToolKind;
import com.workflowplatform.core.selfhealing.domain.incident.enums.RemediationActionType;
import java.util.Objects;
import java.util.Set;

/**
 * Mô tả một action có thể thực thi (write path).
 *
 * <p>Khác {@link AgentTool.ToolSpec} — vốn mô tả "tool LLM thấy" — ActionDefinition mô tả "hành
 * động hệ thống thực thi". Một tool duy nhất ({@code execute_action}) có thể dispatch tới N
 * ActionDefinition. Nhờ đó số tool là hằng số, số action là biến số.
 *
 * <p>Risk tier ở đây là <b>risk thật của action</b> — PolicyGate đọc field này, KHÔNG đọc
 * ToolSpec.risk() (vốn chỉ là envelope MEDIUM).
 */
public record ActionDefinition(
    RemediationActionType actionType,
    String id,
    String description,
    RiskTier risk,
    Set<String> systemBoundParams,
    int timeoutSeconds,
    int maxResultChars,
    JsonNode paramsSchema,
    AgentTool.Exec exec) {

  public ActionDefinition {
    Objects.requireNonNull(actionType, "actionType");
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(description, "description");
    Objects.requireNonNull(risk, "risk");
    Objects.requireNonNull(exec, "exec");
    systemBoundParams = systemBoundParams == null ? Set.of() : Set.copyOf(systemBoundParams);
  }

  public AgentTool.ToolSpec toSpec() {
    return new AgentTool.ToolSpec(
        id,
        description,
        ToolKind.WRITE,
        risk,
        systemBoundParams,
        false,
        timeoutSeconds,
        maxResultChars,
        actionType,
        paramsSchema);
  }
}
