import { ChangeDetectionStrategy, Component, computed, effect, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';

import { WorkerSnapshot } from '../../../../worker-status.store';
import { topicColor } from '../../../utils/topic-color.util';

interface StackSegment {
  readonly color: string;
  readonly count: number;
  readonly topic: string;
}

@Component({
  selector: 'app-live-node-worker',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './live-node-worker.component.html',
  styleUrl: './live-node-worker.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LiveNodeWorkerComponent {
  readonly worker = input.required<WorkerSnapshot>();
  readonly selected = input<boolean>(false);

  readonly highlightedTopic = input<string | null>(null);

  readonly select = output<string | null>();

  protected readonly pulseState = signal(false);
  protected readonly tokenState = signal(false);

  private readonly previousInFlight = signal(0);

  protected readonly isOnline = computed(() => this.worker().status === 'online');

  protected readonly isProcessing = computed(() => this.worker().inFlight > 0);

  protected readonly isHot = computed(() => {
    const worker = this.worker();

    return worker.maxJobs > 0 && worker.inFlight / worker.maxJobs >= 0.8;
  });

  protected readonly isFull = computed(() => {
    const worker = this.worker();

    return worker.maxJobs > 0 && worker.inFlight >= worker.maxJobs;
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

  protected readonly statusLabel = computed(() => {
    if (!this.isOnline()) {
      return 'Offline';
    }

    if (this.isFull()) {
      return 'At capacity';
    }

    if (this.isHot()) {
      return 'High load';
    }

    if (this.isProcessing()) {
      return 'Processing';
    }

    return 'Idle';
  });

  protected readonly shortId = computed(() => {
    const id = this.worker().workerId ?? '';

    if (id.length <= 18) {
      return id;
    }

    return `${id.slice(0, 10)}…${id.slice(-5)}`;
  });

  protected readonly dominantColor = computed(() => {
    let dominantTopic = '';
    let maxCount = 0;

    this.worker().inFlightByTopic.forEach((count, topic) => {
      if (count > maxCount) {
        maxCount = count;
        dominantTopic = topic;
      }
    });

    return dominantTopic ? topicColor(dominantTopic) : '#6366f1';
  });

  protected readonly stackSegments = computed<StackSegment[]>(() => {
    const segments: StackSegment[] = [];

    this.worker().inFlightByTopic.forEach((count, topic) => {
      if (count > 0) {
        segments.push({
          color: topicColor(topic),
          count,
          topic,
        });
      }
    });

    return segments.sort((left, right) => right.count - left.count);
  });

  constructor() {
    effect(() => {
      const current = this.worker().inFlight;
      const previous = this.previousInFlight();

      if (current > previous) {
        this.triggerJobReceivedAnimation();
      }

      this.previousInFlight.set(current);
    });
  }

  protected isSegmentHighlighted(topic: string): boolean {
    return this.highlightedTopic() === topic;
  }

  protected onClick(): void {
    const worker = this.worker();

    this.select.emit(this.selected() ? null : worker.workerId);
  }

  protected onKeydown(event: KeyboardEvent): void {
    if (event.key !== 'Enter' && event.key !== ' ') {
      return;
    }

    event.preventDefault();
    this.onClick();
  }

  private triggerJobReceivedAnimation(): void {
    this.pulseState.set(false);
    this.tokenState.set(false);

    requestAnimationFrame(() => {
      this.pulseState.set(true);
      this.tokenState.set(true);

      window.setTimeout(() => this.pulseState.set(false), 550);

      window.setTimeout(() => this.tokenState.set(false), 900);
    });
  }
}
