import { ProcessDefinitionVersionSummaryResponse } from './processDefinitionVersionSummaryResponse';
import { ProcessDefinitionStatus, ProcessInstanceStats } from './processDefinitionStatus';

export interface ProcessDefinitionDetailResponse {
  id?: string;
  bpmnProcessId?: string;
  name?: string;
  description?: string;
  status?: ProcessDefinitionStatus;
  latestVersion?: number;
  ownerTeamId?: string;
  ownerTeamName?: string;
  tags?: Array<string>;
  instanceStats?: ProcessInstanceStats;
  versions?: Array<ProcessDefinitionVersionSummaryResponse>;
  createdAt?: string;
  updatedAt?: string;
  archivedAt?: string;
  archivedReason?: string;
}
