export type BpmnMessageEventType = 'intermediateCatchEvent' | 'startEvent' | 'receiveTask';

export interface BpmnMessageEventResponse {
  readonly elementId: string;
  readonly elementName: string | null;
  readonly messageName: string;
  readonly correlationKeyExpr: string | null;
  readonly elementType: BpmnMessageEventType;
}
