// tests/testdata/bpmn-factory.ts
// -----------------------------------------------------------------------------
// Sinh nội dung BPMN động cho test EP-001.
// Mỗi test PHẢI có bpmn_process_id unique để tránh conflict xuyên test.
// -----------------------------------------------------------------------------

export interface BpmnOptions {
    processId: string;
    processName?: string;
    serviceTaskTopic?: string;
    omitTaskType?: boolean;
}

/** BPMN hợp lệ - 1 Service Task với topic. */
export function buildValidBpmn(opts: BpmnOptions): string {
    const topicAttr = opts.omitTaskType
        ? ''
        : `<zeebe:taskDefinition type="${opts.serviceTaskTopic ?? 'test.topic'}" />`;

    return `<?xml version="1.0" encoding="UTF-8"?>
<bpmn:definitions xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL"
                  xmlns:zeebe="http://camunda.org/schema/zeebe/1.0"
                  id="Definitions_${opts.processId}"
                  targetNamespace="http://qa.test">
  <bpmn:process id="${opts.processId}" name="${opts.processName ?? opts.processId}" isExecutable="true">
    <bpmn:startEvent id="StartEvent_1"><bpmn:outgoing>Flow_1</bpmn:outgoing></bpmn:startEvent>
    <bpmn:serviceTask id="ServiceTask_1" name="Do Something">
      <bpmn:extensionElements>${topicAttr}</bpmn:extensionElements>
      <bpmn:incoming>Flow_1</bpmn:incoming>
      <bpmn:outgoing>Flow_2</bpmn:outgoing>
    </bpmn:serviceTask>
    <bpmn:endEvent id="EndEvent_1"><bpmn:incoming>Flow_2</bpmn:incoming></bpmn:endEvent>
    <bpmn:sequenceFlow id="Flow_1" sourceRef="StartEvent_1" targetRef="ServiceTask_1" />
    <bpmn:sequenceFlow id="Flow_2" sourceRef="ServiceTask_1" targetRef="EndEvent_1" />
  </bpmn:process>
</bpmn:definitions>`;
}

/** BPMN có XML syntax lỗi - thiếu closing tag. */
export function buildBrokenXmlBpmn(): string {
    return `<?xml version="1.0" encoding="UTF-8"?>
<bpmn:definitions xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL">
  <bpmn:process id="broken" isExecutable="true">
    <bpmn:startEvent id="StartEvent_1">
  <!-- thiếu closing tag -->
</bpmn:definitions>`;
}

/** Sinh process ID unique cho từng test case. */
export function uniqueProcessId(prefix: string): string {
    const ts = Date.now();
    const rand = Math.random().toString(36).substring(2, 8);
    return `${prefix}-${ts}-${rand}`.toLowerCase();
}