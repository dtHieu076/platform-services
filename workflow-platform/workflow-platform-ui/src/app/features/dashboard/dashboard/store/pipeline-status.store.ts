import { Injectable, computed, inject, signal } from '@angular/core';

import { RealtimeService } from '../../../../core/realtime/realtime.service';
import { DashboardService } from '../../services/dashboard.service';
import { PipelineHealth, PipelineStatsResponse } from '../../models/pipelineStatsResponse';

/**
 * Topic WS backend publish pipeline stats định kỳ (mặc định 2s).
 * Khớp với {@code UiRealtimePublisher.TOPIC_ZEEBE_EXPORT_PIPELINE}.
 */
const TOPIC = 'zeebe.export.pipeline';
const SPARKLINE_MAX_POINTS = 30;

/**
 * Signal store theo dõi trạng thái Zeebe Export Pipeline.
 *
 * <p><b>Kiến trúc:</b> WS là nguồn chính (backend push mỗi 2s). HTTP chỉ seed 1 lần khi
 * mount để tránh màn hình trống trong khoảng chờ WS frame đầu tiên.
 *
 * <p>Toàn bộ metric đều số nguyên sequence — không còn byte/MB.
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

  // ── Health view ──
  readonly health = computed<PipelineHealth>(() => {
    const lag = this.walDurableLag();
    const deadLetters = this.unresolvedDeadLetters();
    const bp = this.inflightPct();

    if (deadLetters > 100 || lag > 100_000 || bp >= 95) return 'critical';
    if (deadLetters > 0 || lag > 1_000 || bp >= 80) return 'warning';
    return 'healthy';
  });

  private connected = false;

  connect(): void {
    if (this.connected) return;
    this.connected = true;

    // 1. WS primary — backend push mỗi 2s
    this.realtime.subscribe(TOPIC);
    this.realtime.on<PipelineStatsResponse>(TOPIC).subscribe((ev) => this.apply(ev.payload as PipelineStatsResponse));

    // 2. HTTP seed 1 lần — tránh màn hình trống trong ~2s đầu
    this.api.pipelineStats().subscribe({
      next: (res) => {
        if (res?.data) this.apply(res.data);
      },
      error: () => {
        // Giữ state hiện tại — WS sẽ fill trong vòng 2s
      },
    });
  }

  private apply(snapshot: PipelineStatsResponse): void {
    if (typeof snapshot?.walLastAppendedSequence !== 'number') return;

    this.currentState.set(snapshot);
    this.durabilitySeries.update((prev) => push(prev, snapshot.walDurableLag));
    this.inflightSeries.update((prev) => push(prev, snapshot.inflightRecords));
  }
}

function push(arr: readonly number[], v: number): readonly number[] {
  const next = [...arr, v];
  return next.length > SPARKLINE_MAX_POINTS ? next.slice(next.length - SPARKLINE_MAX_POINTS) : next;
}
