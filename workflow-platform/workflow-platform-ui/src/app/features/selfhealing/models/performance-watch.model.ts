export type WatchElementStatus = 'OK' | 'ANOMALY' | 'LEARNING' | 'STALE';
export type WatchRunStatus = 'HEALTHY' | 'STALE' | 'ERROR' | 'NEVER_RAN';

export interface WatchElement {
  readonly processDefinitionId: string;
  readonly processKey: string;
  readonly processName: string | null;
  readonly elementId: string;
  readonly elementName: string | null;
  readonly jobType: string;
  readonly status: WatchElementStatus;
  readonly bucketCount: number;
  readonly learningSince: string | null;
  readonly lastBucketAt: string | null;
  readonly currentInsightId: string | null;
  readonly lastInsightAt: string | null;
  readonly hoursToReady: number;
  readonly bucketsToReady: number;
}

export interface WatchlistResponse {
  readonly elements: readonly WatchElement[];
}

export interface SystemHealth {
  readonly lastRunAt: string | null;
  readonly nextRunAt: string | null;
  readonly status: WatchRunStatus;
  readonly totalElementsTracked: number;
  readonly totalElementsReady: number;
  readonly totalElementsLearning: number;
  readonly totalElementsStale: number;
  readonly activeAnomalies: number;
  readonly lastRunElementsScanned: number;
  readonly lastRunInsightsCreated: number;
  readonly lastRunElementsFailed: number;
  readonly lastRunError: string | null;
}

export interface PerformanceAlertConfig {
  readonly enabled: boolean;
  readonly channels: readonly string[];
  readonly webhookIds: readonly string[];
  readonly minSeverity: string;
}
