export interface ProcessDefinitionVersionSummaryResponse {
  versionNumber: number;
  zeebeDeploymentKey: number;
  zeebeProcessDefinitionKey: number;
  deploySource: string;
  deployedBy: string;
  deployedByName: string | null;
  deployedAt: string;
  changeSummary: string | null;
}
