export interface DeadLetterItem {
  readonly id: string;
  readonly walSequence: number;
  readonly valueType: string;
  readonly intent: string | null;
  readonly recordKey: number | null;
  readonly processInstanceKey: number | null;
  readonly payload: Record<string, unknown>;
  readonly reason: string;
  readonly errorClass: string | null;
  readonly errorMessage: string | null;
  readonly failedAt: string;
  readonly retryCount: number;
  readonly resolvedAt: string | null;
}
