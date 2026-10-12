import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { LiveStatsTopic } from '../../../models';
import { WorkerSnapshot } from '../../../worker-status.store';
import { topicColor } from '../../utils/topic-color.util';

@Component({
  selector: 'app-service-topic-summary',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './service-topic-summary.component.html',
  styleUrl: './service-topic-summary.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ServiceTopicSummaryComponent {
  readonly topics = input<readonly LiveStatsTopic[]>([]);
  readonly workers = input<readonly WorkerSnapshot[]>([]);

  readonly hoverTopic = output<string | null>();

  protected readonly workerCountByTopic = computed(() => {
    const map = new Map<string, number>();
    for (const w of this.workers()) {
      for (const t of w.topics) {
        map.set(t, (map.get(t) ?? 0) + 1);
      }
    }
    return map;
  });

  protected colorOf(topicName: string): string {
    return topicColor(topicName);
  }

  protected workerCountOf(topicName: string): number {
    return this.workerCountByTopic().get(topicName) ?? 0;
  }

  protected onEnter(topicName: string): void {
    this.hoverTopic.emit(topicName);
  }

  protected onLeave(): void {
    this.hoverTopic.emit(null);
  }

  protected formatThroughput(v: number): string {
    return `${v.toFixed(1)}/min`;
  }

  protected formatAvg(v: number | null): string {
    if (v == null) return '—';
    return `${v.toFixed(0)} ms`;
  }
}
