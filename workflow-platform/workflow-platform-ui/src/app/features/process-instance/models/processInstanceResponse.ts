export interface ProcessInstanceResponse {
  id?: string;
  zeebeProcessInstanceKey?: number;
  processKey?: string;
  processDefinitionId?: string;
  processVersion?: number;
  businessKey?: string;
  status?: string;
  startedByType?: string;
  startTime?: string;
  endTime?: string;
}
