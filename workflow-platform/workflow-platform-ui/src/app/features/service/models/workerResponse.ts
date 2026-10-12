export interface WorkerResponse {
  readonly workerId: string;
  readonly serviceId: string;
  readonly serviceName: string;
  readonly grantedTopics: string[];
  readonly maxJobs: number | null;
  readonly jobTimeoutMs: number | null;
  readonly registeredAt: string;
  readonly lastHeartbeat: string | null;
  readonly metadata: Record<string, unknown> | null;
}
