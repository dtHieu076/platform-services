package com.workflowplatform.core.selfhealing.integration.bpmn;

import com.workflowplatform.core.selfhealing.domain.bpmn.vo.BpmnSnapshot;

public interface BpmnSnapshotParserPort {

  BpmnSnapshot parse(String bpmnXml);
}
