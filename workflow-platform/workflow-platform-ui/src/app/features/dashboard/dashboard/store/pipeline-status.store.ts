import { Injectable, computed, inject, signal } from '@angular/core';

import { RealtimeService } from '../../../../core/realtime/realtime.service';
import { DashboardService } from '../../services/dashboard.service';
import { PipelineHealth, PipelineStatsResponse, ProjectionPendingResponse, ProjectionStatus } from '../../models';

/**
 * Topic WS backend publish pipeline stats định kỳ.
 * Khớp với UiRealtimePublisher.TOPIC_ZEEBE_EXPORT_PIPELINE.
 */
const TOPIC = 'zeebe.export.pipeline';

/**
 * Topic WS backend publish projection-pending statistics.
 * Khớp với UiRealtimePublisher.TOPIC_ZEEBE_EXPORT_PROJECTION.
 */
const PROJECTION_TOPIC = 'zeebe.export.projection';

const SPARKLINE_MAX_POINTS = 30;

/**
 * Signal store theo dõi trạng thái Zeebe Export Pipeline.
 *
 * Pipeline:
 * - WebSocket là nguồn dữ liệu chính.
 * - HTTP chỉ lấy snapshot ban đầu.
 *
 * Projection:
 * - WebSocket là nguồn cập nhật chính.
 * - HTTP chỉ lấy snapshot ban đầu.
 *
 * Không sử dụng polling định kỳ.
 */
@Injectable({ providedIn: 'root' })
export class PipelineStatsStore {
  private readonly realtime = inject(RealtimeService);
  private readonly api = inject(DashboardService);

  private readonly currentState = signal<PipelineStatsResponse | null>(null);
  private readonly durabilitySeries = signal<readonly number[]>([]);
  private readonly inflightSeries = signal<readonly number[]>([]);

  readonly current = this.currentState.asReadonly();
  readonly durabilitySeries$ = this.durabilitySeries.asReadonly();
  readonly inflightSeries$ = this.inflightSeries.asReadonly();

  readonly hasData = computed(() => this.currentState() !== null);

  // ── WAL ──

  readonly walLastAppended = computed(() => this.currentState()?.walLastAppendedSequence ?? 0);

  readonly walLastDurable = computed(() => this.currentState()?.walLastDurableSequence ?? 0);

  readonly walDurableLag = computed(() => this.currentState()?.walDurableLag ?? 0);

  // ── Backpressure ──

  readonly inflightRecords = computed(() => this.currentState()?.inflightRecords ?? 0);

  readonly maxInflightRecords = computed(() => this.currentState()?.maxInflightRecords ?? 1);

  readonly inflightPct = computed(() => {
    const max = this.maxInflightRecords();

    return max <= 0 ? 0 : Math.min(100, (this.inflightRecords() / max) * 100);
  });

  // ── Partition ──

  readonly virtualShardCount = computed(() => this.currentState()?.virtualShardCount ?? 0);

  readonly physicalShardCount = computed(() => this.currentState()?.physicalShardCount ?? 0);

  // ── Batch ──

  readonly batchSize = computed(() => this.currentState()?.batchSize ?? 0);

  readonly batchLingerMs = computed(() => this.currentState()?.batchLingerMs ?? 0);

  // ── Checkpoint & Dead letter ──

  readonly checkpointCount = computed(() => this.currentState()?.checkpointCount ?? 0);

  readonly unresolvedDeadLetters = computed(() => this.currentState()?.unresolvedDeadLetters ?? 0);

  // ── Metadata ──

  readonly sampledAt = computed(() => this.currentState()?.sampledAt ?? null);

  // ── Pipeline Health ──

  readonly health = computed<PipelineHealth>(() => {
    const lag = this.walDurableLag();
    const deadLetters = this.unresolvedDeadLetters();
    const bp = this.inflightPct();

    if (deadLetters > 100 || lag > 100_000 || bp >= 95) {
      return 'critical';
    }

    if (deadLetters > 0 || lag > 1_000 || bp >= 80) {
      return 'warning';
    }

    return 'healthy';
  });

  // ── Projection / PostgreSQL Synchronization ──

  private readonly projectionState = signal<ProjectionPendingResponse | null>(null);

  private readonly projectionRequestFailed = signal(false);

  readonly projectionCurrent = this.projectionState.asReadonly();

  readonly projectionHasData = computed(() => this.projectionState() !== null);

  readonly projectionPendingCount = computed(() => this.projectionState()?.totalPendingCount ?? 0);

  readonly projectionTotalProjected = computed(() => this.projectionState()?.projectionTotalProjected ?? 0);

  readonly projectionTotalFailed = computed(() => this.projectionState()?.projectionTotalFailed ?? 0);

  readonly projectionShards = computed(() => this.projectionState()?.shards ?? []);

  readonly projectionSampledAt = computed(() => this.projectionState()?.sampledAt ?? null);

  readonly projectionFetchFailed = this.projectionRequestFailed.asReadonly();

  /**
   * Trạng thái đồng bộ độc lập với Pipeline Health.
   */
  readonly projectionStatus = computed<ProjectionStatus>(() => {
    if (this.projectionRequestFailed()) {
      return 'unavailable';
    }

    if (!this.projectionState()) {
      return 'loading';
    }

    return this.projectionPendingCount() > 0 ? 'pending' : 'synced';
  });

  // ── Connection ──

  private connected = false;

  /**
   * Khởi tạo các luồng realtime.
   *
   * WebSocket là nguồn cập nhật chính cho cả Pipeline và Projection.
   * HTTP chỉ được sử dụng để lấy snapshot ban đầu.
   */
  connect(): void {
    if (this.connected) {
      return;
    }

    this.connected = true;

    // 1. Subscribe Pipeline statistics.
    this.realtime.subscribe(TOPIC);

    this.realtime.on<PipelineStatsResponse>(TOPIC).subscribe((ev) => {
      this.apply(ev.payload as PipelineStatsResponse);
    });

    // 2. Subscribe Projection statistics.
    this.realtime.subscribe(PROJECTION_TOPIC);

    this.realtime.on<ProjectionPendingResponse>(PROJECTION_TOPIC).subscribe((ev) => {
      this.applyProjection(ev.payload);
    });

    // 3. Initial HTTP snapshot for Pipeline.
    this.api.pipelineStats().subscribe({
      next: (res) => {
        if (res?.data) {
          this.apply(res.data);
        }
      },
      error: () => {
        // Keep current state.
        // WebSocket will continue providing updates.
      },
    });

    // 4. Initial HTTP snapshot for Projection.
    this.api.projectionPending().subscribe({
      next: (res) => {
        if (res?.data) {
          this.applyProjection(res.data);
        } else {
          this.projectionRequestFailed.set(true);
        }
      },
      error: () => {
        // Keep current state.
        // WebSocket can still provide Projection updates.
        if (!this.projectionState()) {
          this.projectionRequestFailed.set(true);
        }
      },
    });
  }

  // ── Apply Pipeline Snapshot ──

  private apply(snapshot: PipelineStatsResponse): void {
    if (typeof snapshot?.walLastAppendedSequence !== 'number') {
      return;
    }

    this.currentState.set(snapshot);

    this.durabilitySeries.update((prev) => push(prev, snapshot.walDurableLag));

    this.inflightSeries.update((prev) => push(prev, snapshot.inflightRecords));
  }

  // ── Apply Projection Snapshot ──

  /**
   * Cập nhật Projection state từ REST hoặc WebSocket.
   *
   * Snapshot cũ hơn không được phép ghi đè dữ liệu mới hơn.
   */
  private applyProjection(snapshot: ProjectionPendingResponse): void {
    if (!snapshot || typeof snapshot.totalPendingCount !== 'number') {
      return;
    }

    const current = this.projectionState();

    if (current) {
      const incomingTime = Date.parse(snapshot.sampledAt);
      const currentTime = Date.parse(current.sampledAt);

      if (Number.isFinite(incomingTime) && Number.isFinite(currentTime) && incomingTime < currentTime) {
        return;
      }
    }

    this.projectionState.set(snapshot);
    this.projectionRequestFailed.set(false);
  }
}

// ── Utility ──

function push(arr: readonly number[], value: number): readonly number[] {
  const next = [...arr, value];

  return next.length > SPARKLINE_MAX_POINTS ? next.slice(next.length - SPARKLINE_MAX_POINTS) : next;
}
