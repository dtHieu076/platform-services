export type RemediationActionType =
  | 'RETRY'
  | 'RESOLVE_WITH_VARIABLE'
  | 'CANCEL_INSTANCE'
  | 'MODIFY_TOKEN'
  | 'COMPENSATION'
  | 'CUSTOM_WEBHOOK'
  | 'ESCALATE';

export type RemediationRiskLevel = 'LOW' | 'MEDIUM' | 'HIGH';

export type RemediationStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'RUNNING' | 'VERIFYING' | 'SUCCEEDED' | 'FAILED';

export interface ProposedAction {
  readonly id: string;
  readonly actionType: RemediationActionType;
  readonly parameters: Record<string, unknown>;
  readonly riskLevel: RemediationRiskLevel;
  readonly autoApprovable: boolean;
  readonly rationale: string | null;
}

export interface VerificationResult {
  readonly succeeded: boolean;
  readonly verifiedAt: string;
  readonly details: string;
}

export interface RemediationRun {
  readonly id: string;
  readonly failureId: string;
  readonly actionType: RemediationActionType;
  readonly parameters: Record<string, unknown>;
  readonly status: RemediationStatus;
  readonly approvedBy: string | null;
  readonly approvedAt: string | null;
  readonly startedAt: string | null;
  readonly completedAt: string | null;
  readonly verificationResult: VerificationResult | null;
  readonly failureReason: string | null;
}

export interface DryRunResult {
  readonly targetInstanceIds: readonly string[];
  readonly actionParams: Record<string, unknown>;
  readonly estimatedImpact: string;
  readonly warning: string | null;
}
