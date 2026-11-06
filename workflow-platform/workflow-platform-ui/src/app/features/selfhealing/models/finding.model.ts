export type EvidenceGroup =
  | 'DATA_TYPE_MISMATCH'
  | 'DIFF_FROM_LAST_SUCCESS'
  | 'CHANGE_CORRELATION'
  | 'BLAST_RADIUS'
  | 'RETRY_PATTERN'
  | 'SILENT_SIGNAL'
  | 'PAST_INCIDENTS';

export type FindingSource = 'RULE' | 'LLM';

export interface Finding {
  readonly evidenceId: string;
  readonly group: EvidenceGroup;
  readonly content: string;
  readonly dataRef: string | null;
  readonly confidence: number;
  readonly source: FindingSource;
}
