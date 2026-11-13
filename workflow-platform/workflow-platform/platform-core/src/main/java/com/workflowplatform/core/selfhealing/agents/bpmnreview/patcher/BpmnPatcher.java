package com.workflowplatform.core.selfhealing.agents.bpmnreview.patcher;

import com.workflowplatform.core.selfhealing.domain.bpmn.vo.BpmnPatchOperation;
import java.util.List;

public interface BpmnPatcher {

  BpmnPatchResult apply(String bpmnXml, List<BpmnPatchOperation> operations);
}