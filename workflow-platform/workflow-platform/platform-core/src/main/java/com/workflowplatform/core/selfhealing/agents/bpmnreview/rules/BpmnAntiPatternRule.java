package com.workflowplatform.core.selfhealing.agents.bpmnreview.rules;

import com.workflowplatform.core.selfhealing.domain.bpmn.vo.AntiPatternDetection;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.AntiPatternSpec;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.BpmnPatchOperation;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.BpmnSnapshot;
import java.util.List;

public interface BpmnAntiPatternRule {

  AntiPatternSpec spec();

  List<AntiPatternDetection> detect(BpmnSnapshot snapshot);

  default List<BpmnPatchOperation> patch(BpmnSnapshot snapshot, AntiPatternDetection detection) {
    return List.of();
  }
}
