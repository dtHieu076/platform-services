import { BpmnMessageEventResponse, BpmnServiceTaskResponse } from '../../models';

export type TopicServiceAssignmentMap = Readonly<Record<string, string | null>>;

export interface DetectedTopic {
  topicName: string;
  serviceTasks: BpmnServiceTaskResponse[];
}
export interface DetectedMessageEvent {
  readonly elementId: string;
  readonly elementName: string | null;
  readonly messageName: string;
  readonly correlationKeyExpr: string | null;
  readonly elementType: BpmnMessageEventResponse['elementType'];
}