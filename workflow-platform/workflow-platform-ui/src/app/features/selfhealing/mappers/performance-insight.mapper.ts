import type {
  EvaluationMetrics,
  EvaluationReport,
  CorrelatedChange,
  DiagnosisType,
  PerformanceInsightDetail,
  PerformanceInsightListItem,
  PerformanceInsightStatus,
  PerformanceSignalKey,
  SignalBreakdown,
  SignalValue,
} from '../models';

export interface BePerformanceInsightResponse {
  readonly id: string;
  readonly environmentId: string;
  readonly elementId: string;
  readonly processKey: string;
  readonly diagnosisType: string;
  readonly signalBreakdown: string | null;
  readonly topologyContext: string | null;
  readonly narrative: string | null;
  readonly suggestedActionType: string | null;
  readonly suggestedActionDetail: string | null;
  readonly status: string;
  readonly timeWindowStart: string;
  readonly timeWindowEnd: string;
  readonly createdAt: string;
  readonly lastSeenAt: string;
}

export interface BeA2EvaluationMetrics {
  readonly precision: number;
  readonly recall: number;
  readonly leadTimeMinutes: number;
  readonly falsePositiveRate: number;
  readonly diagnosisAccuracy: number;
  readonly silenceCorrectness: number;
  readonly sampleCount: number;
}

export interface BeA2EvaluationReport {
  readonly production: BeA2EvaluationMetrics;
  readonly singleMetric: BeA2EvaluationMetrics;
  readonly flatCorrelation: BeA2EvaluationMetrics;
}

const SIGNAL_BAD_WHEN_HIGHER: Record<PerformanceSignalKey, boolean> = {
  LATENCY_P95: true,
  LATENCY_P99: true,
  THROUGHPUT: false,
  RETRY_RATE: true,
  ACTIVATION_LATENCY: true,
  WORKER_HEARTBEAT_JITTER: true,
};

const SIGNAL_LABEL_KEY: Record<PerformanceSignalKey, string> = {
  LATENCY_P95: 'selfhealing.performance.signal.latencyP95',
  LATENCY_P99: 'selfhealing.performance.signal.latencyP99',
  THROUGHPUT: 'selfhealing.performance.signal.throughput',
  RETRY_RATE: 'selfhealing.performance.signal.retryRate',
  ACTIVATION_LATENCY: 'selfhealing.performance.signal.activationLatency',
  WORKER_HEARTBEAT_JITTER: 'selfhealing.performance.signal.workerHeartbeatJitter',
};

export function signalLabelKey(signal: PerformanceSignalKey): string {
  return SIGNAL_LABEL_KEY[signal] ?? `selfhealing.performance.signal.${signal.toLowerCase()}`;
}

export function parseSignalBreakdown(raw: string | null | undefined): SignalBreakdown {
  if (!raw) return { signals: [], anomalyCount: 0, weightedScore: 0 };

  let parsed: Record<string, { v?: number; z?: number; w?: number }>;
  try {
    parsed = JSON.parse(raw);
  } catch {
    return { signals: [], anomalyCount: 0, weightedScore: 0 };
  }

  const signals: SignalValue[] = [];
  let anomalyCount = 0;
  let weightedScore = 0;

  for (const [key, val] of Object.entries(parsed)) {
    const signalKey = key as PerformanceSignalKey;
    const badWhenHigher = SIGNAL_BAD_WHEN_HIGHER[signalKey] ?? true;
    const zScore = typeof val.z === 'number' ? val.z : 0;
    const current = typeof val.v === 'number' ? val.v : 0;
    const weight = typeof val.w === 'number' ? val.w : 0;

    const badZ = badWhenHigher ? Math.max(0, zScore) : Math.max(0, -zScore);
    const isAnomalous = badZ > 2.0;
    if (isAnomalous) {
      anomalyCount++;
      weightedScore += badZ * weight;
    }

    signals.push({ signal: signalKey, current, zScore, weight, badWhenHigher, isAnomalous });
  }

  return { signals, anomalyCount, weightedScore };
}

export function parseTopologyContext(raw: string | null | undefined): CorrelatedChange[] {
  if (!raw) return [];

  const pattern = /^(\w+)@(-?\d+)min\(r=([\d.]+)\)$/;
  const out: CorrelatedChange[] = [];

  for (const part of raw.split(';')) {
    const trimmed = part.trim();
    if (!trimmed) continue;
    const m = trimmed.match(pattern);
    if (!m) continue;
    out.push({
      changeEventId: `pos-${out.length}`,
      changeType: m[1],
      timeDeltaMinutes: parseInt(m[2], 10),
      correlationScore: parseFloat(m[3]),
      rawText: trimmed,
    });
  }

  return out.sort((a, b) => b.correlationScore - a.correlationScore);
}

function buildSignalSummary(breakdown: SignalBreakdown): {
  summary: string;
  anomalyCount: number;
  totalCount: number;
  topLabel: string | null;
  topZ: number | null;
} {
  const { signals, anomalyCount } = breakdown;
  const total = signals.length;
  if (total === 0) {
    return { summary: '', anomalyCount: 0, totalCount: 0, topLabel: null, topZ: null };
  }

  const anomalous = signals.filter((s) => s.isAnomalous);
  if (anomalous.length === 0) {
    return {
      summary: `${total} tín hiệu · không có bất thường`,
      anomalyCount: 0,
      totalCount: total,
      topLabel: null,
      topZ: null,
    };
  }

  const top = [...anomalous].sort((a, b) => {
    const aBad = a.badWhenHigher ? Math.abs(a.zScore) : Math.abs(a.zScore);
    const bBad = b.badWhenHigher ? Math.abs(b.zScore) : Math.abs(b.zScore);
    return bBad - aBad;
  })[0];

  const topZDisplay = top.badWhenHigher ? `+${top.zScore.toFixed(2)}` : `−${Math.abs(top.zScore).toFixed(2)}`;

  return {
    summary: `${anomalyCount}/${total} tín hiệu bất thường · ${humanizeSignal(top.signal)} z=${topZDisplay}`,
    anomalyCount,
    totalCount: total,
    topLabel: humanizeSignal(top.signal),
    topZ: top.zScore,
  };
}

function humanizeSignal(signal: PerformanceSignalKey): string {
  switch (signal) {
    case 'LATENCY_P95':
      return 'Latency p95';
    case 'LATENCY_P99':
      return 'Latency p99';
    case 'THROUGHPUT':
      return 'Throughput';
    case 'RETRY_RATE':
      return 'Retry rate';
    case 'ACTIVATION_LATENCY':
      return 'Activation latency';
    case 'WORKER_HEARTBEAT_JITTER':
      return 'Worker jitter';
    default:
      return signal;
  }
}

export function adaptPerformanceInsightListItem(be: BePerformanceInsightResponse): PerformanceInsightListItem {
  const breakdown = parseSignalBreakdown(be.signalBreakdown);
  const changes = parseTopologyContext(be.topologyContext);
  const signalMeta = buildSignalSummary(breakdown);

  return {
    id: be.id,
    environmentId: be.environmentId,
    elementId: be.elementId,
    processKey: be.processKey,
    diagnosisType: (be.diagnosisType ?? 'UNKNOWN') as DiagnosisType,
    status: (be.status ?? 'NEW') as PerformanceInsightStatus,
    signalSummary: signalMeta.summary,
    anomalySignalCount: signalMeta.anomalyCount,
    totalSignalCount: signalMeta.totalCount,
    topSignalLabel: signalMeta.topLabel,
    topSignalZ: signalMeta.topZ,
    topCorrelation: changes[0] ?? null,
    correlatedChangeCount: changes.length,
    suggestedActionType: be.suggestedActionType ?? 'INVESTIGATE',
    suggestedActionDetail: be.suggestedActionDetail ?? '',
    timeWindowStart: be.timeWindowStart,
    timeWindowEnd: be.timeWindowEnd,
    createdAt: be.createdAt,
    lastSeenAt: be.lastSeenAt,
  };
}

export function adaptPerformanceInsightDetail(be: BePerformanceInsightResponse): PerformanceInsightDetail {
  const base = adaptPerformanceInsightListItem(be);
  const breakdown = parseSignalBreakdown(be.signalBreakdown);
  const changes = parseTopologyContext(be.topologyContext);

  return {
    ...base,
    signalBreakdown: breakdown,
    correlatedChanges: changes,
    topologyContextRaw: be.topologyContext ?? '',
    narrative: be.narrative,
    dedupKey: '',
    providerConfigId: null,
  };
}

export function adaptA2EvaluationMetrics(be: BeA2EvaluationMetrics): EvaluationMetrics {
  return {
    precision: be.precision ?? 0,
    recall: be.recall ?? 0,
    leadTimeMinutes: be.leadTimeMinutes ?? 0,
    falsePositiveRate: be.falsePositiveRate ?? 0,
    diagnosisAccuracy: be.diagnosisAccuracy ?? 0,
    silenceCorrectness: be.silenceCorrectness ?? 0,
    sampleCount: be.sampleCount ?? 0,
  };
}

export function adaptA2EvaluationReport(be: BeA2EvaluationReport): EvaluationReport {
  return {
    production: adaptA2EvaluationMetrics(be.production),
    singleMetricBaseline: adaptA2EvaluationMetrics(be.singleMetric),
    flatCorrelationBaseline: adaptA2EvaluationMetrics(be.flatCorrelation),
  };
}
