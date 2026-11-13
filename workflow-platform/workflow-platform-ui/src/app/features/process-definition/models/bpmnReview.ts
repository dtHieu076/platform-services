export type BpmnSeverity = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type BpmnReviewStatus = 'PENDING' | 'RUNNING' | 'COMPLETED' | 'FAILED';
export type BpmnFindingReviewStatus = 'OPEN' | 'ACCEPTED' | 'DISMISSED';

export interface QualityWarning {
  readonly ruleId: string;
  readonly severity: BpmnSeverity;
  readonly elementId: string;
  readonly elementName: string | null;
  readonly title: string;
}

export interface BpmnFinding {
  readonly id: string;
  readonly reviewId: string;
  readonly ruleId: string;
  readonly severity: BpmnSeverity;
  readonly elementId: string | null;
  readonly elementName: string | null;
  readonly title: string;
  readonly impact: string | null;
  readonly suggestedPatch: string | null;
  readonly confidence: number | null;
  readonly priority: number;
  readonly reviewStatus: BpmnFindingReviewStatus;
  readonly reviewedBy: string | null;
  readonly reviewedAt: string | null;
  readonly reviewNote: string | null;
  readonly createdAt: string;
}

export interface PreviewPatchResponse {
  findingId: string;
  success: boolean;
  newBpmnXml: string | null;
  appliedOperations: string[];
  warnings: string[];
  error: string | null;
}

export interface BpmnReview {
  readonly id: string;
  readonly environmentId: string;
  readonly processDefinitionId: string;
  readonly processDefinitionVersionId: string;
  readonly versionNumber: number;
  readonly status: BpmnReviewStatus;
  readonly trigger: 'AUTO_DEPLOY' | 'MANUAL';
  readonly summary: string | null;
  readonly errorMessage: string | null;
  readonly tokensPrompt: number;
  readonly tokensCompletion: number;
  readonly totalFindings: number;
  readonly openFindings: number;
  readonly acceptedFindings: number;
  readonly dismissedFindings: number;
  readonly findings: readonly BpmnFinding[];
  readonly createdAt: string;
  readonly startedAt: string | null;
  readonly completedAt: string | null;
  readonly updatedAt: string;
}

export interface ReviewFindingRequest {
  readonly note?: string;
}
