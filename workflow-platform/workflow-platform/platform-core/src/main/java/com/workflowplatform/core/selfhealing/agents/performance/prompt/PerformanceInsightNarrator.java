package com.workflowplatform.core.selfhealing.agents.performance.prompt;

import com.workflowplatform.core.selfhealing.core.llm.AgentModelPort;
import com.workflowplatform.core.selfhealing.domain.performance.entity.PerformanceInsightEntity;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PerformanceInsightNarrator {

  private static final Logger log = LoggerFactory.getLogger(PerformanceInsightNarrator.class);

  private final AgentModelPort model;

  public String writeNarrative(PerformanceInsightEntity entity) {
    if (entity.getProviderConfigId() == null) {
      return buildFallbackNarrative(entity);
    }
    try {
      var messages =
          List.of(
              new AgentModelPort.Message("system", systemPrompt()),
              new AgentModelPort.Message("user", buildUserPrompt(entity)));
      var turn =
          model.chat(
              new AgentModelPort.ModelRequest(
                  entity.getEnvironmentId(), entity.getProviderConfigId(), messages, List.of()));
      if (turn.text() == null || turn.text().isBlank()) {
        return buildFallbackNarrative(entity);
      }
      return turn.text();
    } catch (RuntimeException ex) {
      log.warn("performance_narrative_failed insight={} error={}", entity.getId(), ex.getMessage());
      return buildFallbackNarrative(entity);
    }
  }

  private String systemPrompt() {
    return """
    Viết một đoạn narrative tiếng Việt tối đa 5 câu cho insight hiệu năng sau.
    Không thêm số liệu ngoài context. Không suy đoán nguyên nhân ngoài diagnosisType.
    """;
  }

  private String buildUserPrompt(PerformanceInsightEntity entity) {
    return "Element: "
        + entity.getElementId()
        + "\nProcess: "
        + entity.getProcessKey()
        + "\nChẩn đoán: "
        + entity.getDiagnosisType()
        + "\nTín hiệu: "
        + entity.getSignalBreakdown()
        + "\nTương quan: "
        + entity.getTopologyContext()
        + "\nĐề xuất: "
        + entity.getSuggestedActionType()
        + " — "
        + entity.getSuggestedActionDetail();
  }

  private String buildFallbackNarrative(PerformanceInsightEntity entity) {
    return "Element "
        + entity.getElementId()
        + " (process "
        + entity.getProcessKey()
        + ") "
        + "có chẩn đoán "
        + entity.getDiagnosisType()
        + ". "
        + "Đề xuất: "
        + entity.getSuggestedActionDetail();
  }
}
