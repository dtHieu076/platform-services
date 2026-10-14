export interface ServiceMetricsResponse {
  readonly date: string;
  readonly totalJobs: number;
  readonly successCount: number;
  readonly failureCount: number;
  readonly successRate: number;
  readonly p50Ms: number | null;
  readonly p95Ms: number | null;
  readonly p99Ms: number | null;
  readonly avgMs: number | null;
  readonly bucket?: string | null;
}
