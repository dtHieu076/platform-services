package com.workflowplatform.core.processdefinition.integration;

import java.util.List;

public interface BpmnParserPort {

  ParsedBpmn parse(String bpmnContent);

  record ParsedBpmn(
      String bpmnProcessId,
      String processName,
      List<ParsedServiceTask> serviceTasks,
      List<ParsedMessageEvent> messageEvents) {

    public ParsedBpmn {
      serviceTasks = serviceTasks == null ? List.of() : List.copyOf(serviceTasks);
      messageEvents = messageEvents == null ? List.of() : List.copyOf(messageEvents);
    }

    public List<String> referencedTopics() {
      return serviceTasks.stream().map(ParsedServiceTask::topicName).distinct().toList();
    }
  }

  record ParsedServiceTask(String elementId, String elementName, String topicName) {}

  /**
   * Message event trong BPMN: - intermediateCatchEvent có con messageEventDefinition - startEvent
   * có con messageEventDefinition - receiveTask có attribute messageRef trực tiếp
   */
  record ParsedMessageEvent(
      String elementId,
      String elementName,
      String messageName,
      String correlationKeyExpr,
      String elementType) {}
}
