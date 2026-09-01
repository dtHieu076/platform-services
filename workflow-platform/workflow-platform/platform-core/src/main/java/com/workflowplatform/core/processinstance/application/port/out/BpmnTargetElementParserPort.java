package com.workflowplatform.core.processinstance.application.port.out;

public interface BpmnTargetElementParserPort {
    java.util.List<com.workflowplatform.core.processinstance.application.view.BpmnTargetElementView> parseTargets(String bpmnXml);
}
