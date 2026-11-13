import type { CatalogPlaybook, CatalogSuggestion, PlaybookStep, PlaybookVerification } from '../models';
import type { FailureSeverity } from '../models';

/**
 * Map raw response từ `GET /api/v1/selfhealing/catalog/suggestions`.
 *
 * BE gửi `playbook` = output của `IncidentPlaybook.toMap()` — object phẳng có
 * các key: sourceFailure, sourceSession, steps, verification, confidence,
 * confidenceReasons. Entry cũ (trước B1) có thể `playbook = null` → adapter
 * trả null để UI hiển thị fallback thay vì crash.
 */
export function adaptCatalogSuggestion(raw: any): CatalogSuggestion {
  const playbook = raw?.playbook && typeof raw.playbook === 'object' ? adaptPlaybook(raw.playbook) : null;

  return {
    id: String(raw?.id ?? ''),
    environmentId: String(raw?.environmentId ?? ''),
    code: String(raw?.code ?? ''),
    scopeJobType: raw?.scopeJobType ?? null,
    scopeProcessDefinitionId: raw?.scopeProcessDefinitionId ?? null,
    businessMeaning: raw?.businessMeaning ?? null,
    severity: parseSeverity(raw?.severity),
    matchConditions: isObject(raw?.matchConditions) ? raw.matchConditions : {},
    handlingPlan: raw?.handlingPlan ?? null,
    playbook,
    confidence: typeof raw?.confidence === 'number' ? raw.confidence : null,
    estimatedMttrSeconds: typeof raw?.estimatedMttrSeconds === 'number' ? raw.estimatedMttrSeconds : null,
    sourceSessionId: raw?.sourceSessionId ?? null,
    rootCauseSummary: raw?.rootCauseSummary ?? null,
    stepCount: typeof raw?.stepCount === 'number' ? raw.stepCount : 0,
    createdAt: String(raw?.createdAt ?? ''),
  };
}

function adaptPlaybook(raw: any): CatalogPlaybook | null {
  const steps = Array.isArray(raw?.steps) ? raw.steps.map(adaptStep) : [];
  const verification = Array.isArray(raw?.verification) ? raw.verification.map(adaptVerification) : [];

  return {
    version: String(raw?.version ?? '1.0'),
    steps,
    verification,
    rootCauseSummary: readNestedString(raw, 'rootCause', 'summary') ?? '',
    confidence: typeof raw?.confidence === 'number' ? raw.confidence : 0,
    confidenceReasons: Array.isArray(raw?.confidenceReasons)
      ? raw.confidenceReasons.filter((x: unknown): x is string => typeof x === 'string')
      : [],
    matchConditions: isObject(raw?.matchConditions) ? raw.matchConditions : {},
    sourceFailureId: readNestedString(raw, 'sourceFailure', 'failureId'),
  };
}

function adaptStep(raw: any): PlaybookStep {
  return {
    order: typeof raw?.order === 'number' ? raw.order : 0,
    tool: String(raw?.tool ?? 'execute_action'),
    actionType: String(raw?.actionType ?? 'unknown'),
    params: isObject(raw?.params) ? raw.params : {},
    policyDecision: raw?.policyDecision ?? null,
    approvalOutcome: raw?.approvalOutcome ?? null,
    result: String(raw?.result ?? 'success'),
    evidenceRef: raw?.evidenceRef ?? null,
  };
}

function adaptVerification(raw: any): PlaybookVerification {
  return {
    type: String(raw?.type ?? 'UNKNOWN'),
    args: isObject(raw?.args) ? raw.args : {},
    outcome: String(raw?.outcome ?? 'UNKNOWN'),
  };
}

function parseSeverity(raw: unknown): FailureSeverity | null {
  if (typeof raw !== 'string') return null;
  const up = raw.toUpperCase();
  if (up === 'LOW' || up === 'MEDIUM' || up === 'HIGH' || up === 'CRITICAL') {
    return up as FailureSeverity;
  }
  return null;
}

function isObject(v: unknown): v is Record<string, unknown> {
  return !!v && typeof v === 'object' && !Array.isArray(v);
}

function readNestedString(m: Record<string, unknown>, outer: string, inner: string): string | null {
  const o = m[outer];
  if (!isObject(o)) return null;
  const v = o[inner];
  return v == null ? null : String(v);
}
