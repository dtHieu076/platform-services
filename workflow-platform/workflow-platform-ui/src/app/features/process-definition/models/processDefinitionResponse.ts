import { ProcessDefinitionStatus } from './processDefinitionStatus';

export interface ProcessDefinitionResponse { 
    processDefinitionId?: string;
    bpmnProcessId?: string;
    name?: string;
    versionNumber?: number;
    zeebeDeploymentKey?: number;
    zeebeProcessDefinitionKey?: number;
    status?: ProcessDefinitionStatus;
    ownerTeamId?: string;
    ownerTeamName?: string;
    tags?: Array<string>;
    deployedBy?: string;
    deployedAt?: string;
    suspendedInstanceCount?: number;
}

