export interface Filter { 
    status?: Array<string>;
    processDefinitionId?: string;
    processKey?: string;
    businessKey?: string;
    startedByServiceId?: string;
    startedAfter?: string;
    startedBefore?: string;
    hasIncident?: boolean;
}

