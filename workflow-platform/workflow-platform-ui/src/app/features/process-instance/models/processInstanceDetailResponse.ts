import { ActiveJobItem } from './activeJobItem';
import { VariableItem } from './variableItem';
import { ActiveElement } from './activeElement';
import { OpenIncidentItem } from './openIncidentItem';


export interface ProcessInstanceDetailResponse { 
    id?: string;
    zeebeProcessInstanceKey?: number;
    processDefinitionId?: string;
    processKey?: string;
    processName?: string;
    processVersion?: number;
    businessKey?: string;
    status?: string;
    startedByType?: string;
    startedByName?: string;
    startTime?: string;
    endTime?: string;
    terminateReason?: string;
    activeElements?: Array<ActiveElement>;
    variables?: Array<VariableItem>;
    activeJobs?: Array<ActiveJobItem>;
    openIncidents?: Array<OpenIncidentItem>;
}

