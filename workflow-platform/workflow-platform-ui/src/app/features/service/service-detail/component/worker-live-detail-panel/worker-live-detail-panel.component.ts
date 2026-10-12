import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { WorkerSnapshot } from '../../../worker-status.store';
import { topicColor } from '../../utils/topic-color.util';
import { RouterLink } from '@angular/router';

interface TopicBreakdownEntry {
  readonly topic: string;
  readonly count: number;
  readonly color: string;
}

@Component({
  selector: 'app-worker-live-detail-panel',
  standalone: true,
  imports: [CommonModule, RouterLink, DateRelativePipe],
  templateUrl: './worker-live-detail-panel.component.html',
  styleUrl: './worker-live-detail-panel.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WorkerLiveDetailPanelComponent {
  readonly worker = input.required<WorkerSnapshot>();
  readonly serviceId = input.required<string>();

  readonly close = output<void>();

  protected readonly isOnline = computed(() => this.worker().status === 'online');
  protected readonly topicColor = topicColor;

  protected readonly topicBreakdown = computed<TopicBreakdownEntry[]>(() => {
    const w = this.worker();
    const entries: TopicBreakdownEntry[] = [];
    w.inFlightByTopic.forEach((count, topic) => {
      entries.push({ topic, count, color: topicColor(topic) });
    });
    entries.sort((a, b) => b.count - a.count);
    return entries;
  });
  protected readonly uptimeLabel = computed(() => {
    const startedAt = this.worker().startedAt;

    if (!startedAt) {
      return '—';
    }

    return this.formatDuration(Date.now() - Date.parse(startedAt));
  });

  protected readonly oldestActiveLabel = computed(() => {
    const lockedAt = this.worker().oldestActiveLockedAt;

    if (!lockedAt) {
      return '—';
    }

    return this.formatDuration(Date.now() - Date.parse(lockedAt));
  });

  protected formatMetricDuration(value: number | null): string {
    if (value === null) {
      return '—';
    }

    if (value < 1000) {
      return `${Math.round(value)} ms`;
    }

    return `${(value / 1000).toFixed(2)} s`;
  }

  private formatDuration(milliseconds: number): string {
    if (!Number.isFinite(milliseconds) || milliseconds < 0) {
      return '—';
    }

    const seconds = Math.floor(milliseconds / 1000);

    if (seconds < 60) {
      return `${seconds}s`;
    }

    const minutes = Math.floor(seconds / 60);

    if (minutes < 60) {
      return `${minutes}m ${seconds % 60}s`;
    }

    const hours = Math.floor(minutes / 60);

    const remainingMinutes = minutes % 60;

    if (hours < 24) {
      return `${hours}h ${remainingMinutes}m`;
    }

    const days = Math.floor(hours / 24);

    return `${days}d ${hours % 24}h`;
  }
  protected readonly dominantColor = computed(() => {
    const breakdown = this.topicBreakdown();
    return breakdown.length > 0 ? breakdown[0].color : '#6366f1';
  });

  protected readonly pulseStats = computed(() => {
    const p = this.worker().pulse;
    if (p.length === 0) return { peak: 0, avg: 0, min: 0 };
    const peak = Math.max(...p);
    const min = Math.min(...p);
    const avg = p.reduce((a, b) => a + b, 0) / p.length;
    return { peak, avg: Math.round(avg * 10) / 10, min };
  });

  protected readonly availableSlots = computed(() => {
    const worker = this.worker();

    return Math.max(0, worker.maxJobs - worker.inFlight);
  });

  protected readonly utilizationPct = computed(() => {
    const worker = this.worker();

    if (worker.maxJobs <= 0) {
      return 0;
    }

    return Math.min(100, Math.max(0, (worker.inFlight / worker.maxJobs) * 100));
  });

  protected onClose(): void {
    this.close.emit();
  }
}
