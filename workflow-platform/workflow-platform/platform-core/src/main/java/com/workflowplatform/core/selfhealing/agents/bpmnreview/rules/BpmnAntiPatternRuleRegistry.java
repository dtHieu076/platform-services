package com.workflowplatform.core.selfhealing.agents.bpmnreview.rules;

import com.workflowplatform.core.selfhealing.domain.bpmn.vo.AntiPatternDetection;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.BpmnSnapshot;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class BpmnAntiPatternRuleRegistry {

  private final List<BpmnAntiPatternRule> rules;

  public BpmnAntiPatternRuleRegistry(List<BpmnAntiPatternRule> rules) {
    this.rules = rules == null ? List.of() : List.copyOf(rules);
  }

  public List<AntiPatternDetection> detectAll(BpmnSnapshot snapshot) {
    if (snapshot == null) return List.of();
    return rules.stream().flatMap(r -> r.detect(snapshot).stream()).toList();
  }

  public int ruleCount() {
    return rules.size();
  }
}
