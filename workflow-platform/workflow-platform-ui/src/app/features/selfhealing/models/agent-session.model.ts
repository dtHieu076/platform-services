export type AgentSessionStatus =
  | 'QUEUED'
  | 'RUNNING'
  | 'WAITING_APPROVAL'
  | 'WAITING_OBSERVATION'
  | 'WAITING_HUMAN'
  | 'COMPLETED'
  | 'FAILED'
  | 'CANCELLED';

export type AgentOutcome = 'RESOLVED_VERIFIED' | 'MITIGATED_UNVERIFIED' | 'HANDED_OFF' | 'NO_ACTION_NEEDED';

export type AgentStepType =
  | 'LLM_REQUEST'
  | 'MODEL_TURN'
  | 'REASONING'
  | 'TOOL_CALL'
  | 'TOOL_RESULT'
  | 'HUMAN_REQUEST'
  | 'HUMAN_ANSWER'
  | 'SYSTEM_NOTE'
  | 'FINISH_ATTEMPT'
  | 'FINISH_REJECTED'
  | 'REPORT';

export interface AgentStepView {
  readonly seq: number;
  readonly type: AgentStepType | string;
  readonly role: string | null;
  readonly content: string | null;
  readonly toolName: string | null;
  readonly toolArgs: Record<string, unknown> | null;
  readonly toolResult: Record<string, unknown> | null;
  readonly evidenceRef: string | null;
  readonly policyDecision: string | null;
  readonly riskTier: string | null;
  readonly createdAt: string;
}

export interface AgentReportRootCause {
  readonly summary: string;
  readonly evidenceRefs: readonly string[];
}

export interface AgentReportActionTaken {
  readonly toolName: string;
  readonly params: Record<string, unknown>;
  readonly result: Record<string, unknown>;
  readonly policyDecision: string;
}

export type CriterionOutcome = 'PASS' | 'FAIL' | 'UNKNOWN';

export interface AgentReportCriterionResult {
  readonly type: string;
  readonly args: Record<string, unknown>;
  readonly outcome: CriterionOutcome | string;
}

export interface AgentReportVerification {
  readonly criteria: readonly AgentReportCriterionResult[];
  readonly allPass: boolean;
}

export interface AgentReportCatalogSuggestion {
  readonly code: string;
  readonly matchConditions: Record<string, unknown>;
  readonly businessMeaning: string;
  readonly severity: string;
  readonly handlingPlan: string;
  readonly playbook: Record<string, unknown>;
}

export interface AgentReport {
  readonly outcome: AgentOutcome;
  readonly summary: string;
  readonly rootCause: AgentReportRootCause | null;
  readonly actionsTaken: readonly AgentReportActionTaken[];
  readonly verification: AgentReportVerification | null;
  readonly followUp: readonly string[];
  readonly catalogSuggestion: AgentReportCatalogSuggestion | null;
}

export type AgentPlanStatus = 'ACTIVE' | 'COMPLETED' | 'ABANDONED';

export type AgentPlanStepStatus = 'PENDING' | 'IN_PROGRESS' | 'DONE' | 'FAILED' | 'SKIPPED';

export interface AgentPlanStep {
  readonly index: number;
  readonly description: string;
  readonly expectedTool: string | null;
  readonly expectedParams: Record<string, unknown>;
  readonly status: AgentPlanStepStatus;
  readonly outcome: string | null;
  readonly evidenceRefs: readonly string[];
  readonly startedAt: string | null;
  readonly completedAt: string | null;
}

export interface AgentPlan {
  readonly id: string;
  readonly version: number;
  readonly status: AgentPlanStatus;
  readonly rationale: string;
  readonly steps: readonly AgentPlanStep[];
  readonly createdAt: string;
  readonly updatedAt: string;
  readonly completedAt: string | null;
}

export interface AgentSession {
  readonly id: string;
  readonly failureId: string;
  readonly status: AgentSessionStatus;
  readonly mode: string;
  readonly outcome: AgentOutcome | null;
  readonly stepCount: number;
  readonly writeCount: number;
  readonly tokensPrompt: number;
  readonly tokensCompletion: number;
  readonly briefing: Record<string, unknown>;
  readonly report: AgentReport | null;
  readonly plan: AgentPlan | null;
  readonly steps: readonly AgentStepView[];
  readonly createdAt: string;
  readonly endedAt: string | null;
}
export interface AgentReportView {
  readonly sessionId: string;
  readonly markdown: string;
  readonly generatedAt: string | null;
}

export interface AgentRoiTrendPoint {
  readonly periodStart: string;
  readonly savedMinutes: number;
  readonly sessionCount: number;
}

export interface AgentRoiOverview {
  readonly from: string;
  readonly to: string;
  readonly totalSessions: number;
  readonly completedSuccess: number;
  readonly completedPartial: number;
  readonly failed: number;
  readonly totalEstimatedMinutesSaved: number;
  readonly avgHumanTouchesPerIncident: number;
  readonly trend: readonly AgentRoiTrendPoint[];
}
