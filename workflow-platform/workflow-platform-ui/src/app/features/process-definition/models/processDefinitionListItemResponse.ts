import { ProcessDefinitionStatus } from './processDefinitionStatus';

export interface ProcessDefinitionListItemResponse {
  id: string;
  bpmnProcessId: string;
  name: string;
  description: string | null;
  status: ProcessDefinitionStatus;
  latestVersion: number;
  ownerTeamId: string | null;
  ownerTeamName: string | null;
  tags: string[];
  runningInstanceCount: number;
  openIncidentCount: number;
  createdAt: string;
  updatedAt: string;
}