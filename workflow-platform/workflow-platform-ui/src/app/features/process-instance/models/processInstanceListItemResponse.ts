export interface ProcessInstanceListItemResponse { 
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
    openIncidentCount?: number;
    startTime?: string;
    endTime?: string;
}

