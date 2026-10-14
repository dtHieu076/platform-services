export interface WebhookStatsResponse {
  readonly totalLast24h: number;
  readonly successLast24h: number;
  readonly failedLast24h: number;
  readonly rejectedLast24h: number;
  readonly successRate: number;
}
