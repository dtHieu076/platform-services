/**
 * Tổng hợp metrics cho toàn bộ range — phục vụ KPI cards.
 * Sparkline arrays cho phép FE render mini-chart không cần đọc lại items.
 */
export interface ServiceMetricsSummary {
  readonly totalJobs: number;
  readonly successCount: number;
  readonly failureCount: number;
  readonly avgSuccessRate: number;
  readonly avgP50Ms: number | null;
  readonly avgP95Ms: number | null;
  readonly avgP99Ms: number | null;
  readonly avgMs: number | null;
  readonly sparklineTotalJobs: readonly number[];
  readonly sparklineSuccessRate: readonly number[];
}

export const EMPTY_SERVICE_METRICS_SUMMARY: ServiceMetricsSummary = {
  totalJobs: 0,
  successCount: 0,
  failureCount: 0,
  avgSuccessRate: 0,
  avgP50Ms: null,
  avgP95Ms: null,
  avgP99Ms: null,
  avgMs: null,
  sparklineTotalJobs: [],
  sparklineSuccessRate: [],
};
