import type { Diagnosis } from './diagnosis.model';
import type { FailureTransition } from './failureTransition.model';
import type { Finding } from './finding.model';
import type { ProposedAction } from './remediation.model';

export type FailureStatus =
  'DETECTED' | 'INVESTIGATING' | 'AWAITING_APPROVAL' | 'REMEDIATING' | 'VERIFYING' | 'RESOLVED' | 'ESCALATED';

export type FailureType = 'JOB_FAILED' | 'INCIDENT' | 'STUCK' | 'WORKER_SILENT';

export type FailureSeverity = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

export type ClassificationSource = 'CATALOG' | 'LLM' | 'RULE' | 'MANUAL';

export interface ContextFinding {
  readonly evidenceId: string;
  readonly group: string;
  readonly content: string;
  readonly dataRef: string | null;
  readonly confidence: number;
}

export interface ContextRawExcerpt {
  readonly excerptId: string;
  readonly source: string;
  readonly content: string;
}

export interface ContextPrecedent {
  readonly failureId: string;
  readonly summary: string;
  readonly resolution: string;
}

export interface ContextPackData {
  readonly failureSummary: string | null;
  readonly findings: readonly ContextFinding[];
  readonly rawExcerpts: readonly ContextRawExcerpt[];
  readonly precedents: readonly ContextPrecedent[];
  readonly businessContext: Readonly<Record<string, unknown>>;
  readonly allowedActions: readonly string[];
  readonly metadata: Readonly<Record<string, unknown>>;
  readonly variablesAtFailure: Readonly<Record<string, unknown>>;
  readonly capturedAt: string | null;
  readonly llmCalledAt: string | null;
  readonly promptHash: string | null;
}

export interface FailureListItem {
  readonly id: string;
  readonly fingerprint: string;
  readonly type: FailureType;
  readonly status: FailureStatus;
  readonly severity: FailureSeverity;
  readonly processDefinitionId: string | null;
  readonly processName: string | null;
  readonly elementId: string | null;
  readonly elementName: string | null;
  readonly jobType: string | null;
  readonly errorCode: string | null;
  readonly normalizedMessage: string | null;
  readonly affectedInstanceCount: number;
  readonly classificationSource: ClassificationSource;
  readonly slaDeadline: string | null;
  readonly detectedAt: string;
  readonly lastUpdatedAt: string;
  readonly aiSuggested: boolean;
  readonly agentSessionCount: number;
  readonly lastAgentSessionStatus: string | null;
  readonly lastAgentSessionOutcome: string | null;
}

export interface ImpactSummary {
  readonly affectedInstanceCount: number;
  readonly businessKeys: readonly string[];
  readonly slaRiskCount: number;
  readonly instanceIds: readonly string[];
}

export interface FailureSummary {
  readonly pendingApproval: number;
  readonly investigating: number;
  readonly resolved24h: number;
  readonly mttr24hSeconds: number;
}

export interface Precedent {
  readonly failureId: string;
  readonly fingerprint: string;
  readonly processName: string | null;
  readonly rootCause: string | null;
  readonly action: string | null;
  readonly outcome: 'RESOLVED' | 'ESCALATED' | 'FAILED';
  readonly resolvedAt: string;
}

export interface FailureDetail extends FailureListItem {
  readonly affectedInstanceIds: readonly string[];
  readonly contextPackRef: string | null;
  readonly diagnosis: Diagnosis | null;
  readonly impact: ImpactSummary;
  readonly transitions: readonly FailureTransition[];
  readonly findings: readonly Finding[];
  readonly precedents: readonly Precedent[];
  readonly proposedActions: readonly ProposedAction[];
  readonly contextPack: ContextPackData | null;
}
