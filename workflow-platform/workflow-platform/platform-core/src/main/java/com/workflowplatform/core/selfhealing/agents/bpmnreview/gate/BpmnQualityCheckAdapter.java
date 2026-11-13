package com.workflowplatform.core.selfhealing.agents.bpmnreview.gate;

import com.workflowplatform.core.processdefinition.integration.BpmnQualityCheckPort;
import com.workflowplatform.core.selfhealing.agents.bpmnreview.rules.BpmnAntiPatternRuleRegistry;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.AntiPatternSeverity;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.BpmnSnapshot;
import com.workflowplatform.core.selfhealing.integration.bpmn.BpmnSnapshotParserPort;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/*
chạy rule engine trên BPMN content
Cho phép deploy flow hiển thị cảnh báo trong response trước khi deploy thực sự,
nhưng không chặn (soft gate)
*/

@Slf4j
@Component
@RequiredArgsConstructor
public class BpmnQualityCheckAdapter implements BpmnQualityCheckPort {

  private final BpmnSnapshotParserPort parser;
  private final BpmnAntiPatternRuleRegistry rules;

  @Override
  public List<QualityWarning> check(String bpmnContent, String minSeverity) {
    try {
      AntiPatternSeverity threshold = parseThreshold(minSeverity);
      BpmnSnapshot snapshot = parser.parse(bpmnContent);
      return rules.detectAll(snapshot).stream()
          .filter(d -> d.spec().defaultSeverity().atLeast(threshold))
          .map(d ->
              new QualityWarning(
                  d.spec().ruleId(),
                  d.spec().defaultSeverity().name(),
                  d.elementId(),
                  d.elementName(),
                  d.spec().title()))
          .toList();
    } catch (RuntimeException ex) {
      log.warn("bpmn_quality_check_failed error={}", ex.getMessage());
      return List.of();
    }
  }

  private static AntiPatternSeverity parseThreshold(String raw) {
    if (raw == null || raw.isBlank()) return AntiPatternSeverity.MEDIUM;
    try {
      return AntiPatternSeverity.valueOf(raw.trim().toUpperCase());
    } catch (IllegalArgumentException ex) {
      return AntiPatternSeverity.MEDIUM;
    }
  }
}
