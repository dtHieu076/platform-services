import { BpmnServiceTaskResponse } from './bpmnServiceTaskResponse';
import { BpmnMessageEventResponse } from './bpmnMessageEventResponse';

export interface ValidateBpmnResponse {
  valid: boolean;
  bpmnProcessId: string | null;
  errors: string[];
  warnings: string[];
  serviceTasks: BpmnServiceTaskResponse[];
  messageEvents: BpmnMessageEventResponse[];
}
