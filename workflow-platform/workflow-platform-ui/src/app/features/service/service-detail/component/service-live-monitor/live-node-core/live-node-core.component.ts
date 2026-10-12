import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { CommonModule } from '@angular/common';

import { LiveStatsCore, LiveStatsTopicRef } from '../../../../models';
import { topicColor } from '../../../utils/topic-color.util';

@Component({
  selector: 'app-live-node-core',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './live-node-core.component.html',
  styleUrl: './live-node-core.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LiveNodeCoreComponent {
  readonly serviceName = input.required<string>();
  readonly core = input.required<LiveStatsCore>();

  readonly listenedTopics = input<readonly LiveStatsTopicRef[]>([]);
  readonly completed60s = input<number>(0);

  protected readonly capacityPct = computed(() => {
    const core = this.core();

    if (core.totalCapacity <= 0) {
      return 0;
    }

    return Math.min(100, Math.max(0, (core.totalInFlight / core.totalCapacity) * 100));
  });

  protected readonly availableSlots = computed(() => {
    const core = this.core();

    return Math.max(0, core.totalCapacity - core.totalInFlight);
  });

  protected readonly isProcessing = computed(() => this.core().totalInFlight > 0);

  protected readonly isHot = computed(() => this.capacityPct() >= 80);

  protected readonly isFull = computed(
    () => this.core().totalCapacity > 0 && this.core().totalInFlight >= this.core().totalCapacity,
  );

  protected readonly statusLabel = computed(() => {
    const core = this.core();

    if (core.workerOnlineCount <= 0) {
      return 'Offline';
    }

    if (this.isFull()) {
      return 'At capacity';
    }

    if (this.isHot()) {
      return 'High load';
    }

    return 'Healthy';
  });

  protected readonly visibleTopics = computed(() => this.listenedTopics().slice(0, 3));

  protected readonly remainingTopicCount = computed(() =>
    Math.max(0, this.listenedTopics().length - this.visibleTopics().length),
  );

  protected colorOf(topicName: string): string {
    return topicColor(topicName);
  }

  protected formatAge(value: string | null): string {
    if (!value) {
      return '—';
    }
    const timestamp = Date.parse(value);
    if (!Number.isFinite(timestamp)) {
      return '—';
    }
    const seconds = Math.max(0, Math.floor((Date.now() - timestamp) / 1000));
    if (seconds < 60) {
      return `${seconds}s`;
    }
    const minutes = Math.floor(seconds / 60);
    if (minutes < 60) {
      return `${minutes}m`;
    }
    return `${Math.floor(minutes / 60)}h`;
  }
}
