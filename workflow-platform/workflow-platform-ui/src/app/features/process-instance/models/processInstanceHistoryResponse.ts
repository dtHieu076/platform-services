import { AdminActionItem } from './adminActionItem';
import { ElementHistoryItem } from './elementHistoryItem';
import { IncidentHistoryItem } from './incidentHistoryItem';
import { VariableHistoryItem } from './variableHistoryItem';

export interface ProcessInstanceHistoryResponse {
  instanceId: string;
  processKey: string;
  businessKey: string | null;
  startTime: string;
  endTime: string | null;
  status: string;

  elementHistory: ElementHistoryItem[];
  variableHistory: VariableHistoryItem[];
  incidentHistory: IncidentHistoryItem[];
  adminActions: AdminActionItem[];

  truncated: boolean;
}
