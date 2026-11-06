import type { RemediationActionType } from './remediation.model';

export interface AnalyticsOverview {
  readonly mttrP50Seconds: number;
  readonly mttrP95Seconds: number;
  readonly autoFixRate: number;
  readonly wrongActionCount: number;
  readonly silentErrorCount: number;
}

export interface MttrPoint {
  readonly timestamp: string;
  readonly p50Seconds: number;
  readonly p95Seconds: number;
}

export interface AutoFixRatePoint {
  readonly timestamp: string;
  readonly autoFixedCount: number;
  readonly manualCount: number;
  readonly rate: number;
}

export interface LlmUsagePoint {
  readonly timestamp: string;
  readonly callCount: number;
  readonly model: string;
  readonly purpose: string;
}

export interface WrongActionItem {
  readonly failureId: string;
  readonly actionType: RemediationActionType;
  readonly approvedBy: string;
  readonly outcome: string;
  readonly occurredAt: string;
}

export interface SilentErrorPoint {
  readonly timestamp: string;
  readonly detectedCount: number;
}
