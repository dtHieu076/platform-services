export type PerformanceInsightStatus = 'NEW' | 'ACKNOWLEDGED' | 'ACTIONED' | 'DISMISSED' | 'FALSE_ALARM';

export type DiagnosisType =
  | 'RESOURCE_CONTENTION'
  | 'LOGIC_REGRESSION'
  | 'CONFIG_MISMATCH'
  | 'CAPACITY_SHORTAGE'
  | 'TRAFFIC_SHIFT'
  | 'DEGRADING_TREND'
  | 'IDLE_WORKER'
  | 'UNUSED_ELEMENT'
  | 'UNKNOWN';

export type PerformanceSignalKey =
  'LATENCY_P95' | 'LATENCY_P99' | 'THROUGHPUT' | 'RETRY_RATE' | 'ACTIVATION_LATENCY' | 'WORKER_HEARTBEAT_JITTER';

export type PerformanceFeedback = 'USEFUL' | 'ACKNOWLEDGED' | 'FALSE_ALARM' | 'DISMISSED';

export interface SignalValue {
  readonly signal: PerformanceSignalKey;
  readonly current: number;
  readonly zScore: number;
  readonly weight: number;
  readonly badWhenHigher: boolean;
  readonly isAnomalous: boolean;
}

export interface SignalBreakdown {
  readonly signals: readonly SignalValue[];
  readonly anomalyCount: number;
  readonly weightedScore: number;
}

export interface CorrelatedChange {
  readonly changeEventId: string;
  readonly changeType: string;
  readonly correlationScore: number;
  readonly timeDeltaMinutes: number;
  readonly rawText: string;
}

export interface PerformanceInsightListItem {
  readonly id: string;
  readonly environmentId: string;
  readonly elementId: string;
  readonly processKey: string;
  readonly diagnosisType: DiagnosisType;
  readonly status: PerformanceInsightStatus;
  readonly signalSummary: string;
  readonly anomalySignalCount: number;
  readonly totalSignalCount: number;
  readonly topSignalLabel: string | null;
  readonly topSignalZ: number | null;
  readonly topCorrelation: CorrelatedChange | null;
  readonly correlatedChangeCount: number;
  readonly suggestedActionType: string;
  readonly suggestedActionDetail: string;
  readonly timeWindowStart: string;
  readonly timeWindowEnd: string;
  readonly createdAt: string;
  readonly lastSeenAt: string;
}

export interface PerformanceInsightDetail extends PerformanceInsightListItem {
  readonly signalBreakdown: SignalBreakdown;
  readonly correlatedChanges: readonly CorrelatedChange[];
  readonly topologyContextRaw: string;
  readonly narrative: string | null;
  readonly dedupKey: string;
  readonly providerConfigId: string | null;
}

export interface PerformanceInsightSummary {
  readonly totalCount: number;
  readonly newCount: number;
  readonly acknowledgedCount: number;
  readonly actionedCount: number;
  readonly dismissedCount: number;
  readonly falseAlarmCount: number;
}

export interface EvaluationMetrics {
  readonly precision: number;
  readonly recall: number;
  readonly leadTimeMinutes: number;
  readonly falsePositiveRate: number;
  readonly diagnosisAccuracy: number;
  readonly silenceCorrectness: number;
  readonly sampleCount: number;
}

export interface EvaluationReport {
  readonly production: EvaluationMetrics;
  readonly singleMetricBaseline: EvaluationMetrics;
  readonly flatCorrelationBaseline: EvaluationMetrics;
}
