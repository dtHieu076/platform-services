import type { ClassificationSource } from './failure.model';
import type { ProposedAction } from './remediation.model';

export interface RootCause {
  readonly summary: string;
  readonly detail: string;
  readonly confidence: number;
  readonly evidenceIds: readonly string[];
}

export interface Diagnosis {
  readonly rootCauses: readonly RootCause[];
  readonly evidenceIds: readonly string[];
  readonly confidence: number;
  readonly proposedActions: readonly ProposedAction[];
  readonly businessExplanation: string;
  readonly source: ClassificationSource;
  readonly llmModel: string | null;
  readonly llmCallLogId: string | null;
}
