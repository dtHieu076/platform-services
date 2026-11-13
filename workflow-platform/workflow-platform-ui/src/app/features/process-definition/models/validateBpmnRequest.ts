import { DeployProcessDefinitionRequest } from './deployProcessDefinitionRequest';

export interface ValidateBpmnRequest {
  bpmnContent: string;
  fileName: string;
  deployRequest?: DeployProcessDefinitionRequest;
}
