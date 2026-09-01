package com.workflowplatform.core.processdefinition.application.port.out;

import java.util.List;

/**
 * Outbound Port: Contract for extracting structural information from BPMN XML files.
 */
public interface BpmnParserPort {

    ParsedBpmn parse(String bpmnContent);

    record ParsedBpmn(
            String bpmnProcessId,
            String processName,
            List<String> referencedTopics
    ) {
        public ParsedBpmn {
            referencedTopics = (referencedTopics == null) ? List.of() : List.copyOf(referencedTopics);
        }
    }
}