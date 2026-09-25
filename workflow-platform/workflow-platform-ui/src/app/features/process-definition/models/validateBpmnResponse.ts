import {
  BpmnServiceTaskResponse
} from './bpmnServiceTaskResponse';

export interface ValidateBpmnResponse {
  valid: boolean;
  bpmnProcessId: string | null;
  errors: string[];
  warnings: string[];
  serviceTasks: BpmnServiceTaskResponse[];
}