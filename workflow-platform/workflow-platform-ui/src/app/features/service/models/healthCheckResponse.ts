/**
 * Response của 1 health check record cho service.
 *
 * Nguồn sự thật: ServiceHealthCheckResponse.java (backend integration module).
 */
export interface HealthCheckResponse {
  readonly id: string;
  readonly serviceId: string;
  /** 'up' | 'down' | 'degraded' */
  readonly status: string;
  readonly message: string | null;
  readonly latencyMs: number | null;
  readonly metadata: Record<string, unknown> | null;
  readonly checkedAt: string;
}
