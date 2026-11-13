import { BpmnServiceTaskResponse } from './bpmnServiceTaskResponse';
import { BpmnMessageEventResponse } from './bpmnMessageEventResponse';
import { QualityWarning } from './bpmnReview';

export interface ValidateBpmnResponse {
  valid: boolean;
  canDeploy: boolean;
  bpmnProcessId: string | null;
  errors: string[];
  warnings: string[];
  serviceTasks: BpmnServiceTaskResponse[];
  messageEvents: BpmnMessageEventResponse[];
  designWarnings: QualityWarning[];
  agentReviewId: string | null;
}
