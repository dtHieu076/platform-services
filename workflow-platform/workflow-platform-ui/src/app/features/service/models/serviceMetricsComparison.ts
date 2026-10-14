/**
 * Delta % so với kỳ liền trước (cùng độ dài range).
 * null = không có dữ liệu kỳ trước, hoặc không tính được delta (previous = 0).
 */
export interface ServiceMetricsComparison {
  readonly throughputDeltaPct: number | null;
  readonly successRateDeltaPct: number | null;
  readonly p95DeltaPct: number | null;
}

export const EMPTY_SERVICE_METRICS_COMPARISON: ServiceMetricsComparison = {
  throughputDeltaPct: null,
  successRateDeltaPct: null,
  p95DeltaPct: null,
};
