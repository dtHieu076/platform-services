import { VariableHistoryItem } from './variableHistoryItem';
import { AdminActionItem } from './adminActionItem';
import { ElementHistoryItem } from './elementHistoryItem';
import { IncidentHistoryItem } from './incidentHistoryItem';


export interface ProcessInstanceHistoryResponse { 
    instanceId?: string;
    processKey?: string;
    businessKey?: string;
    startTime?: string;
    endTime?: string;
    status?: string;
    elementHistory?: Array<ElementHistoryItem>;
    variableHistory?: Array<VariableHistoryItem>;
    incidentHistory?: Array<IncidentHistoryItem>;
    adminActions?: Array<AdminActionItem>;
}

