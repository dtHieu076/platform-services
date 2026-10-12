import { Injectable, computed, inject, signal } from '@angular/core';

import { RealtimeService } from '../../core/realtime/realtime.service';
import { LiveStatsWorker } from './models';

const TOPIC = 'worker.status';
const PULSE_BUFFER_SIZE = 20;

export type WorkerOnlineStatus = 'online' | 'offline';

export interface WorkerStatusChange {
  workerId: string;
  serviceId: string;
  status: WorkerOnlineStatus;
  topics: string[];
  lastHeartbeat: string;
  occurredAt: string;
  inFlight?: number;
  maxJobs?: number;
  inFlightByTopic?: Record<string, number>;
}

export interface WorkerSnapshot {
  readonly workerId: string;
  readonly serviceId: string;
  readonly topics: readonly string[];
  readonly lastHeartbeat: string;
  readonly status: WorkerOnlineStatus;

  readonly inFlight: number;
  readonly maxJobs: number;
  readonly inFlightByTopic: ReadonlyMap<string, number>;
  readonly pulse: readonly number[];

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

type WorkerObservability = Pick<
  WorkerSnapshot,
  | 'version'
  | 'zone'
  | 'startedAt'
  | 'oldestActiveLockedAt'
  | 'completed60s'
  | 'failed60s'
  | 'avgDurationMs60s'
  | 'p95DurationMs60s'
  | 'unresolvedIncidentCount'
  | 'recentIncidentIds'
>;

@Injectable({
  providedIn: 'root',
})
export class WorkerStatusStore {
  private readonly realtime = inject(RealtimeService);

  private readonly workersById = signal<ReadonlyMap<string, WorkerSnapshot>>(new Map());

  private readonly wsEventReceived = signal(false);

  private readonly seenServiceIds = signal<ReadonlySet<string>>(new Set());

  readonly allWorkers = computed<WorkerSnapshot[]>(() => Array.from(this.workersById().values()));

  readonly onlineWorkers = computed<WorkerSnapshot[]>(() =>
    this.allWorkers().filter((worker) => worker.status === 'online'),
  );

  readonly onlineCounts = computed<ReadonlyMap<string, number>>(() => {
    const counts = new Map<string, number>();

    for (const worker of this.onlineWorkers()) {
      counts.set(worker.serviceId, (counts.get(worker.serviceId) ?? 0) + 1);
    }

    return counts;
  });

  readonly knownServiceIds = this.seenServiceIds.asReadonly();

  constructor() {
    this.realtime.subscribe(TOPIC);

    this.realtime.on<WorkerStatusChange>(TOPIC).subscribe((event) => {
      const payload = event.payload;

      if (!payload) {
        return;
      }

      this.wsEventReceived.set(true);
      this.markServiceSeen(payload.serviceId);
      this.apply(payload);
    });
  }

  // ============================================================
  // PUBLIC — READ
  // ============================================================

  onlineCount(serviceId: string): number {
    return this.onlineCounts().get(serviceId) ?? 0;
  }

  statusOf(workerId: string): WorkerOnlineStatus | null {
    return this.workersById().get(workerId)?.status ?? null;
  }

  workersOfService(serviceId: string): WorkerSnapshot[] {
    return this.onlineWorkers().filter((worker) => worker.serviceId === serviceId);
  }

  workerCountForTopic(serviceId: string, topicName: string): number {
    if (!serviceId || !topicName) {
      return 0;
    }

    return this.workersOfService(serviceId).filter((worker) => worker.topics.includes(topicName)).length;
  }

  latestHeartbeat(serviceId: string): string | null {
    const workers = this.workersOfService(serviceId);

    if (workers.length === 0) {
      return null;
    }

    let latest = workers[0].lastHeartbeat;

    for (const worker of workers) {
      if (worker.lastHeartbeat > latest) {
        latest = worker.lastHeartbeat;
      }
    }

    return latest;
  }

  // ============================================================
  // PUBLIC — SEED FROM HTTP WORKER LIST
  // ============================================================

  seedWorkersFromHttp(
    workers: ReadonlyArray<{
      workerId: string;
      serviceId: string;
      grantedTopics?: readonly string[] | null;
      lastHeartbeat?: string | null;
    }>,
  ): void {
    if (this.wsEventReceived()) {
      return;
    }

    if (workers.length === 0) {
      return;
    }

    const current = new Map(this.workersById());

    const seen = new Set(this.seenServiceIds());

    const currentTime = new Date().toISOString();

    let mutated = false;

    for (const worker of workers) {
      if (!worker.workerId || !worker.serviceId) {
        continue;
      }

      seen.add(worker.serviceId);

      if (current.has(worker.workerId)) {
        continue;
      }

      current.set(worker.workerId, {
        workerId: worker.workerId,
        serviceId: worker.serviceId,
        topics: worker.grantedTopics ? [...worker.grantedTopics] : [],
        lastHeartbeat: worker.lastHeartbeat ?? currentTime,
        status: 'online',
        inFlight: 0,
        maxJobs: 0,
        inFlightByTopic: new Map(),
        pulse: [],
        ...emptyObservability(),
      });

      mutated = true;
    }

    if (mutated) {
      this.workersById.set(current);
    }

    if (seen.size !== this.seenServiceIds().size) {
      this.seenServiceIds.set(seen);
    }
  }

  // ============================================================
  // PUBLIC — SEED/REFRESH FROM LIVE-STATS POLLING
  // ============================================================

  seedFromLiveStats(serviceId: string, workers: readonly LiveStatsWorker[]): void {
    if (!serviceId) {
      return;
    }

    const current = new Map(this.workersById());

    const seen = new Set(this.seenServiceIds());

    seen.add(serviceId);

    let mutated = false;

    for (const worker of workers) {
      if (!worker.workerId) {
        continue;
      }

      const existing = current.get(worker.workerId);

      /*
       * WebSocket chịu trách nhiệm cập nhật trạng thái
       * tức thời: heartbeat, in-flight và capacity.
       *
       * Live-stats polling chịu trách nhiệm cập nhật
       * observability aggregate: duration, completed,
       * failed, incident và worker metadata.
       *
       * Nếu chưa có snapshot WebSocket thì dùng toàn bộ
       * runtime snapshot từ live-stats.
       */
      current.set(worker.workerId, {
        workerId: worker.workerId,
        serviceId,
        topics: [...worker.listenedTopics],
        lastHeartbeat: existing?.lastHeartbeat ?? worker.lastHeartbeat,
        status: existing?.status ?? 'online',

        inFlight: existing?.inFlight ?? worker.inFlight,
        maxJobs: existing?.maxJobs ?? worker.maxJobs,
        inFlightByTopic: existing?.inFlightByTopic ?? new Map(Object.entries(worker.inFlightByTopic ?? {})),
        pulse: existing?.pulse ?? [],

        version: worker.version,
        zone: worker.zone,
        startedAt: worker.startedAt,
        oldestActiveLockedAt: worker.oldestActiveLockedAt,

        completed60s: worker.completed60s,
        failed60s: worker.failed60s,
        avgDurationMs60s: worker.avgDurationMs60s,
        p95DurationMs60s: worker.p95DurationMs60s,

        unresolvedIncidentCount: worker.unresolvedIncidentCount,
        recentIncidentIds: [...worker.recentIncidentIds],
      });

      mutated = true;
    }

    if (mutated) {
      this.workersById.set(current);
    }

    if (seen.size !== this.seenServiceIds().size) {
      this.seenServiceIds.set(seen);
    }
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private markServiceSeen(serviceId: string | undefined): void {
    if (!serviceId) {
      return;
    }

    const seen = new Set(this.seenServiceIds());

    if (seen.has(serviceId)) {
      return;
    }

    seen.add(serviceId);
    this.seenServiceIds.set(seen);
  }

  private apply(payload: WorkerStatusChange): void {
    if (!payload || !payload.workerId || !payload.serviceId) {
      return;
    }

    const current = new Map(this.workersById());

    if (payload.status === 'offline') {
      current.delete(payload.workerId);
      this.workersById.set(current);
      return;
    }

    const existing = current.get(payload.workerId);

    const pulse = existing ? [...existing.pulse] : [];

    if (typeof payload.inFlight === 'number') {
      pulse.push(payload.inFlight);

      while (pulse.length > PULSE_BUFFER_SIZE) {
        pulse.shift();
      }
    }

    const observability = existing ? observabilityOf(existing) : emptyObservability();

    current.set(payload.workerId, {
      workerId: payload.workerId,
      serviceId: payload.serviceId,
      topics: payload.topics ?? [],
      lastHeartbeat: payload.lastHeartbeat,
      status: payload.status,

      inFlight: payload.inFlight ?? existing?.inFlight ?? 0,

      maxJobs: payload.maxJobs ?? existing?.maxJobs ?? 0,

      inFlightByTopic: payload.inFlightByTopic
        ? new Map(Object.entries(payload.inFlightByTopic))
        : (existing?.inFlightByTopic ?? new Map()),

      pulse,
      ...observability,
    });

    this.workersById.set(current);
  }
}

function observabilityOf(snapshot: WorkerSnapshot): WorkerObservability {
  return {
    version: snapshot.version,
    zone: snapshot.zone,
    startedAt: snapshot.startedAt,
    oldestActiveLockedAt: snapshot.oldestActiveLockedAt,
    completed60s: snapshot.completed60s,
    failed60s: snapshot.failed60s,
    avgDurationMs60s: snapshot.avgDurationMs60s,
    p95DurationMs60s: snapshot.p95DurationMs60s,
    unresolvedIncidentCount: snapshot.unresolvedIncidentCount,
    recentIncidentIds: [...snapshot.recentIncidentIds],
  };
}

function emptyObservability(): WorkerObservability {
  return {
    version: null,
    zone: null,
    startedAt: null,
    oldestActiveLockedAt: null,
    completed60s: 0,
    failed60s: 0,
    avgDurationMs60s: null,
    p95DurationMs60s: null,
    unresolvedIncidentCount: 0,
    recentIncidentIds: [],
  };
}
