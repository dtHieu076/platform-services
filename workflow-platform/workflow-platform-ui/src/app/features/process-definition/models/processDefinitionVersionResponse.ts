export interface ProcessDefinitionVersionResponse { 
    versionNumber?: number;
    zeebeDeploymentKey?: number;
    zeebeProcessDefinitionKey?: number;
    deploySource?: string;
    deployedBy?: string;
    deployedByName?: string;
    deployedAt?: string;
    changeSummary?: string;
    bpmnContent?: string;
}

