package com.workflowplatform.core.processinstance.infrastructure.bpmn;

import com.workflowplatform.core.processinstance.application.port.out.BpmnTargetElementParserPort;
import com.workflowplatform.core.processinstance.application.view.BpmnTargetElementView;
import java.util.List;

public final class BpmnTargetElementParserAdapter implements BpmnTargetElementParserPort { public List<BpmnTargetElementView> parseTargets(String bpmnXml){return List.of();} }
