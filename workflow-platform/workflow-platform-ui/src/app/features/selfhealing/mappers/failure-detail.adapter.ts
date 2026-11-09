import type {
  ClassificationSource,
  ContextPackData,
  Diagnosis,
  FailureDetail,
  FailureSeverity,
  FailureStatus,
  FailureTransition,
  FailureType,
  Finding,
  ImpactSummary,
  Precedent,
  ProposedAction,
  RemediationActionType,
  RemediationRiskLevel,
} from '../models';

export interface BeFailureFinding {
  readonly id?: string;
  readonly evidenceId: string;
  readonly evidenceGroup: string;
  readonly content: string;
  readonly dataRef?: string | null;
  readonly confidence?: number | null;
  readonly createdAt?: string;
}

export interface BeFailureTransition {
  readonly id: string;
  readonly fromStatus: string | null;
  readonly toStatus: string;
  readonly reason: string | null;
  readonly actorType: string;
  readonly actorId: string | null;
  readonly actorName: string | null;
  readonly occurredAt: string;
}

export interface BeContextFinding {
  readonly evidenceId: string;
  readonly group: string;
  readonly content: string;
  readonly dataRef: string | null;
  readonly confidence: number | null;
}

export interface BeContextRawExcerpt {
  readonly excerptId: string;
  readonly source: string;
  readonly content: string;
}

export interface BeContextPrecedent {
  readonly failureId: string;
  readonly summary: string | null;
  readonly resolution: string | null;
}

export interface BeContextPack {
  readonly failureSummary: string | null;
  readonly findings: readonly BeContextFinding[] | null;
  readonly rawExcerpts: readonly BeContextRawExcerpt[] | null;
  readonly precedents: readonly BeContextPrecedent[] | null;
  readonly businessContext: Record<string, unknown> | null;
  readonly allowedActions: readonly string[] | null;
  readonly metadata: Record<string, unknown> | null;
  readonly variablesAtFailure: Record<string, unknown> | null;
  readonly capturedAt: string | null;
  readonly llmCalledAt: string | null;
  readonly promptHash: string | null;
}

export interface BeFailureDetail {
  readonly id: string;
  readonly environmentId: string;
  readonly fingerprint: string;
  readonly type: string;
  readonly status: string;
  readonly severity: string;
  readonly processDefinitionId: string | null;
  readonly processName: string | null;
  readonly processDefinitionVersion: number | null;
  readonly elementId: string | null;
  readonly elementName: string | null;
  readonly jobType: string | null;
  readonly errorCode: string | null;
  readonly normalizedMessage: string | null;
  readonly affectedInstanceIds: readonly string[] | null;
  readonly affectedInstanceCount: number;
  readonly classificationSource: string | null;
  readonly diagnosis: Record<string, unknown> | null;
  readonly impact: Record<string, unknown> | null;
  readonly ownerTeamId: string | null;
  readonly ownerTeamName: string | null;
  readonly slaDeadline: string | null;
  readonly detectedAt: string;
  readonly triagedAt: string | null;
  readonly resolvedAt: string | null;
  readonly createdAt: string;
  readonly updatedAt: string;
  readonly findings: readonly BeFailureFinding[] | null;
  readonly transitions: readonly BeFailureTransition[] | null;
  readonly contextPack: BeContextPack | null;
}

export function adaptFailureDetail(be: BeFailureDetail): FailureDetail {
  const instanceIds = be.affectedInstanceIds ?? [];
  const diagnosis = adaptDiagnosis(be.diagnosis, be.classificationSource);

  return {
    id: be.id,
    fingerprint: be.fingerprint,
    type: be.type as FailureType,
    status: be.status as FailureStatus,
    severity: be.severity as FailureSeverity,
    classificationSource: (be.classificationSource ?? 'RULE') as ClassificationSource,

    processDefinitionId: be.processDefinitionId,
    processName: be.processName,
    elementId: be.elementId,
    elementName: be.elementName,
    jobType: be.jobType,

    errorCode: be.errorCode,
    normalizedMessage: be.normalizedMessage,

    affectedInstanceCount: be.affectedInstanceCount,
    affectedInstanceIds: [...instanceIds],

    slaDeadline: be.slaDeadline,
    detectedAt: be.detectedAt,
    lastUpdatedAt: be.updatedAt,
    aiSuggested: be.classificationSource === 'LLM',

    contextPackRef: null,
    diagnosis,
    impact: adaptImpact(be.impact, instanceIds, be.affectedInstanceCount),
    findings: (be.findings ?? []).map(adaptFinding),
    precedents: [] as Precedent[],
    proposedActions: diagnosis?.proposedActions ?? [],

    transitions: (be.transitions ?? []).map(adaptTransition),
    contextPack: be.contextPack ? adaptContextPack(be.contextPack) : null,

    agentSessionCount: 0,
    lastAgentSessionStatus: null,
    lastAgentSessionOutcome: null,
  };
}

function adaptDiagnosis(raw: Record<string, unknown> | null, classificationSource: string | null): Diagnosis | null {
  if (!raw || Object.keys(raw).length === 0) return null;

  return {
    rootCauses: Array.isArray(raw['rootCauses'])
      ? (raw['rootCauses'] as any[]).map((rc) => ({
          summary: String(rc?.summary ?? ''),
          detail: String(rc?.detail ?? rc?.summary ?? ''),
          confidence: toNumber(rc?.confidence, 0),
          evidenceIds: toStrArray(rc?.evidenceIds),
        }))
      : [],
    evidenceIds: toStrArray(raw['evidenceIds']),
    confidence: toNumber(raw['confidence'], 0),
    proposedActions: adaptProposedActionsRaw(raw['proposedActions']),
    businessExplanation: String(raw['businessExplanation'] ?? ''),
    source: (classificationSource ?? 'RULE') as ClassificationSource,
    llmModel: typeof raw['llmModel'] === 'string' ? raw['llmModel'] : null,
    llmCallLogId: typeof raw['llmCallLogId'] === 'string' ? raw['llmCallLogId'] : null,
  };
}

function adaptProposedActionsRaw(raw: unknown): ProposedAction[] {
  if (!Array.isArray(raw)) return [];
  return raw.map((a: any, idx: number) => ({
    id: `action-${idx}`,
    actionType: (a?.actionType ?? 'ESCALATE') as RemediationActionType,
    parameters: isObject(a?.params) ? (a.params as Record<string, unknown>) : {},
    riskLevel: inferRisk(a?.actionType) as RemediationRiskLevel,
    autoApprovable: false,
    rationale: typeof a?.rationale === 'string' ? a.rationale : null,
  }));
}

function adaptFinding(be: BeFailureFinding): Finding {
  return {
    evidenceId: be.evidenceId,
    group: mapEvidenceGroup(be.evidenceGroup),
    content: be.content ?? '',
    dataRef: be.dataRef ?? null,
    confidence: be.confidence ?? 0,
    source: 'RULE',
  };
}

function adaptImpact(
  raw: Record<string, unknown> | null,
  instanceIds: readonly string[],
  fallbackCount: number,
): ImpactSummary {
  return {
    affectedInstanceCount: toNumber(raw?.['affectedInstanceCount'], fallbackCount),
    businessKeys: toStrArray(raw?.['businessKeys']),
    slaRiskCount: toNumber(raw?.['slaRiskCount'], 0),
    instanceIds: [...instanceIds],
  };
}

function adaptTransition(be: BeFailureTransition): FailureTransition {
  return {
    id: be.id,
    failureId: '',
    fromStatus: be.fromStatus as FailureStatus | null,
    toStatus: be.toStatus as FailureStatus,
    reason: be.reason,
    actorType: be.actorType as any,
    actorId: be.actorId,
    actorName: be.actorName,
    occurredAt: be.occurredAt,
  };
}

function adaptContextPack(be: BeContextPack): ContextPackData {
  return {
    failureSummary: be.failureSummary ?? null,
    findings: (be.findings ?? []).map((f) => ({
      evidenceId: f.evidenceId,
      group: f.group,
      content: f.content,
      dataRef: f.dataRef,
      confidence: f.confidence ?? 0,
    })),
    rawExcerpts: (be.rawExcerpts ?? []).map((e) => ({
      excerptId: e.excerptId,
      source: e.source,
      content: e.content,
    })),
    precedents: (be.precedents ?? []).map((p) => ({
      failureId: p.failureId,
      summary: p.summary ?? '',
      resolution: p.resolution ?? '',
    })),
    businessContext: be.businessContext ?? {},
    allowedActions: be.allowedActions ?? [],
    metadata: be.metadata ?? {},
    variablesAtFailure: be.variablesAtFailure ?? {},
    capturedAt: be.capturedAt,
    llmCalledAt: be.llmCalledAt,
    promptHash: be.promptHash,
  };
}

function mapEvidenceGroup(g: string | null | undefined): Finding['group'] {
  switch (g) {
    case 'TYPE_DRIFT':
      return 'DATA_TYPE_MISMATCH';
    case 'LAST_SUCCESS_DIFF':
      return 'DIFF_FROM_LAST_SUCCESS';
    case 'CHANGE_CORRELATION':
      return 'CHANGE_CORRELATION';
    case 'BLAST_RADIUS':
      return 'BLAST_RADIUS';
    case 'RETRY_PATTERN':
      return 'RETRY_PATTERN';
    case 'SILENCE_SIGNAL':
      return 'SILENT_SIGNAL';
    case 'HISTORICAL_PRECEDENT':
      return 'PAST_INCIDENTS';
    default:
      return 'RETRY_PATTERN';
  }
}

function inferRisk(actionType: string | null | undefined): RemediationRiskLevel {
  switch ((actionType ?? '').toUpperCase()) {
    case 'RETRY':
    case 'ESCALATE':
      return 'LOW';
    case 'RESOLVE_WITH_VARIABLE':
    case 'CUSTOM_WEBHOOK':
      return 'MEDIUM';
    case 'CANCEL_INSTANCE':
    case 'MODIFY_TOKEN':
    case 'COMPENSATION':
      return 'HIGH';
    default:
      return 'MEDIUM';
  }
}

function toNumber(v: unknown, fallback: number): number {
  const n = typeof v === 'number' ? v : Number(v);
  return Number.isFinite(n) ? n : fallback;
}

function toStrArray(v: unknown): string[] {
  return Array.isArray(v) ? v.filter((x): x is string => typeof x === 'string') : [];
}

function isObject(v: unknown): v is Record<string, unknown> {
  return !!v && typeof v === 'object' && !Array.isArray(v);
}
