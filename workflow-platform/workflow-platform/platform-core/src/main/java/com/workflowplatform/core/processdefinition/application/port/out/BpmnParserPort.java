package com.workflowplatform.core.processdefinition.application.port.out;

import java.util.List;

public interface BpmnParserPort {

    ParsedBpmn parse(String bpmnContent);

    record ParsedBpmn(
            String bpmnProcessId,
            String processName,
            List<ParsedServiceTask> serviceTasks
    ) {

        public ParsedBpmn {
            serviceTasks = serviceTasks == null
                    ? List.of()
                    : List.copyOf(serviceTasks);
        }

        public List<String> referencedTopics() {
            return serviceTasks.stream()
                    .map(ParsedServiceTask::topicName)
                    .distinct()
                    .toList();
        }
    }

    record ParsedServiceTask(
            String elementId,
            String elementName,
            String topicName
            ) {
    }
}