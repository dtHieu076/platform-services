import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TranslatePipe } from '@ngx-translate/core';
import { PipelineStatsStore } from '../../store/pipeline-status.store';


@Component({
  selector: 'app-queue-monitor',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  templateUrl: './queue-monitor.component.html',
  styleUrl: './queue-monitor.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class QueueMonitorComponent {
  private readonly store = inject(PipelineStatsStore);

  protected readonly hasData = this.store.hasData;
  protected readonly health = this.store.health;

  // ── WAL ──
  protected readonly walLastAppended = this.store.walLastAppended;
  protected readonly walLastDurable = this.store.walLastDurable;
  protected readonly walDurableLag = this.store.walDurableLag;

  // ── Backpressure ──
  protected readonly inflightRecords = this.store.inflightRecords;
  protected readonly maxInflightRecords = this.store.maxInflightRecords;
  protected readonly inflightPct = this.store.inflightPct;

  // ── Partition ──
  protected readonly virtualShardCount = this.store.virtualShardCount;
  protected readonly physicalShardCount = this.store.physicalShardCount;

  // ── Batch ──
  protected readonly batchSize = this.store.batchSize;
  protected readonly batchLingerMs = this.store.batchLingerMs;

  // ── Checkpoint & Dead letter ──
  protected readonly checkpointCount = this.store.checkpointCount;
  protected readonly unresolvedDeadLetters = this.store.unresolvedDeadLetters;

  // ── Sparkline ──
  protected readonly lagSeries = this.store.durabilitySeries$;
  protected readonly inflightSeries = this.store.inflightSeries$;

  protected readonly lagSparklinePath = computed(() => buildSparkline(this.lagSeries(), 80, 20));

  protected readonly statusLabelKey = computed(() => `dashboard.pipeline.status.${this.health()}`);

  // ── Projection / PostgreSQL synchronization ──

  protected readonly projectionHasData = this.store.projectionHasData;

  protected readonly projectionPendingCount = this.store.projectionPendingCount;

  protected readonly projectionTotalProjected = this.store.projectionTotalProjected;

  protected readonly projectionTotalFailed = this.store.projectionTotalFailed;

  protected readonly projectionShards = this.store.projectionShards;

  protected readonly projectionStatus = this.store.projectionStatus;

  protected readonly projectionFetchFailed = this.store.projectionFetchFailed;

  protected readonly projectionSampledAt = this.store.projectionSampledAt;
}

function buildSparkline(data: readonly number[], w: number, h: number): string {
  if (data.length < 2) return '';
  const max = Math.max(...data, 1);
  const step = w / (data.length - 1);
  return data
    .map((v, i) => {
      const x = i * step;
      const y = h - (v / max) * (h - 2) - 1;
      return `${x.toFixed(1)},${y.toFixed(1)}`;
    })
    .join(' ');
}
