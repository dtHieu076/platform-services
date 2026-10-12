export interface LiveStatsTopicRef {
  readonly topicId: string;
  readonly topicName: string;
}

export interface LiveStatsServiceRef {
  readonly id: string;
  readonly name: string;
  readonly displayName: string;
  readonly status: string;
  readonly listenedTopics: readonly LiveStatsTopicRef[];
}

export interface LiveStatsCore {
  readonly workerOnlineCount: number;
  readonly workerRegisteredCount: number;
  readonly totalCapacity: number;
  readonly totalInFlight: number;
  readonly availableSlots: number;
  readonly pendingJobs: number;
  readonly oldestPendingCreatedAt: string | null;
}

export interface LiveStatsWorker {
  readonly workerId: string;
  readonly maxJobs: number;
  readonly inFlight: number;
  readonly inFlightByTopic: Readonly<Record<string, number>>;
  readonly listenedTopics: readonly string[];
  readonly lastHeartbeat: string;

  readonly version: string | null;
  readonly zone: string | null;
  readonly startedAt: string | null;

  readonly oldestActiveLockedAt: string | null;

  readonly completed60s: number;
  readonly failed60s: number;
  readonly avgDurationMs60s: number | null;
  readonly p95DurationMs60s: number | null;

  readonly unresolvedIncidentCount: number;
  readonly recentIncidentIds: readonly string[];
}

export interface LiveStatsTopic {
  readonly topicId: string;
  readonly topicName: string;
  readonly inFlight: number;
  readonly pending: number;
  readonly completed60s: number;
  readonly failed60s: number;
  readonly avgDurationMs: number | null;
}

export interface LiveStatsSummary24h {
  readonly completed: number;
  readonly failed: number;
  readonly successRate: number;
  readonly avgDurationMs: number | null;
}

export interface ServiceLiveStatsResponse {
  readonly timestamp: string;
  readonly service: LiveStatsServiceRef;
  readonly core: LiveStatsCore;
  readonly workers: readonly LiveStatsWorker[];
  readonly topics: readonly LiveStatsTopic[];
  readonly summary24h: LiveStatsSummary24h;
}
