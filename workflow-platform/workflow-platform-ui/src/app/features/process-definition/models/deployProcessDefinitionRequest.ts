export interface DeployProcessDefinitionRequest { 
    name?: string;
    description?: string;
    ownerTeamId: string;
    tags?: Array<string>;
    migrationPolicy?: string;
    changeSummary?: string;
    deploySource?: string;
}

