import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { LiveStatsTopic } from '../../../models';
import { WorkerSnapshot } from '../../../worker-status.store';
import { topicColor } from '../../utils/topic-color.util';

@Component({
  selector: 'app-service-topic-summary',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <div class="panel__title-group">
          <h3 class="panel__title">Topic Summary</h3>
          <p class="panel__hint">Thống kê hiệu suất theo từng topic</p>
        </div>
      </header>

      <div class="panel__body panel__body--flush">
        @if (topics().length === 0) {
          <div class="state-card state-card--empty">
            <p>Chưa có topic nào được cấu hình</p>
          </div>
        } @else {
          <table class="data-table">
            <thead>
              <tr>
                <th style="width: 32px;"></th>
                <th>Topic</th>
                <th class="text-right">Workers</th>
                <th class="text-right">In-flight</th>
                <th class="text-right">Pending</th>
                <th class="text-right">Completed / 60s</th>
                <th class="text-right">Avg</th>
              </tr>
            </thead>
            <tbody>
              @for (t of topics(); track t.topicId) {
                <tr (mouseenter)="onEnter(t.topicName)" (mouseleave)="onLeave()">
                  <td>
                    <span class="status-dot" [style.background]="colorOf(t.topicName)" aria-hidden="true"></span>
                  </td>
                  <td><span class="code-inline">{{ t.topicName }}</span></td>
                  <td class="text-right"><span class="metric">{{ workerCountOf(t.topicName) }}</span></td>
                  <td class="text-right"><span class="metric">{{ t.inFlight }}</span></td>
                  <td class="text-right"><span class="metric">{{ t.pending }}</span></td>
                  <td class="text-right"><span class="metric">{{ t.completed60s | number }}</span></td>
                  <td class="text-right"><span class="metric">{{ formatAvg(t.avgDurationMs) }}</span></td>
                </tr>
              }
            </tbody>
          </table>
        }
      </div>
    </section>
  `,
  styles: [`
    :host {
      --ink:           #15243b;
      --ink-strong:    #14284b;
      --muted:         #637083;
      --line:          #dce2e9;
      --line-soft:     #e9edf2;
      --surface:       #ffffff;
      --surface-soft:  #f8fafc;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      --easing:       cubic-bezier(0.16, 1, 0.3, 1);
      display: block;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .panel {
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 16px;
      overflow: hidden;
    }

    .panel__header {
      padding: 20px 24px;
      border-bottom: 1px solid var(--line-soft);
    }

    .panel__title-group { display: flex; flex-direction: column; gap: 4px; }

    .panel__title {
      margin: 0;
      font-size: 15px;
      font-weight: 500;
      line-height: 1.4;
      color: var(--ink);
    }

    .panel__hint {
      margin: 0;
      font-size: 12px;
      line-height: 1.7;
      color: var(--muted);
    }

    .panel__body { padding: 20px 24px; }
    .panel__body--flush { padding: 0; }

    .state-card--empty {
      padding: 48px 24px;
      text-align: center;
    }
    .state-card--empty p { margin: 0; font-size: 13px; color: var(--muted); }

    .data-table {
      width: 100%;
      border-collapse: collapse;
      font-size: 12px;
    }

    .data-table th {
      padding: 12px 24px;
      text-align: left;
      font-size: 10px;
      font-weight: 500;
      text-transform: none;
      letter-spacing: 0;
      color: var(--muted);
      background: var(--surface-soft);
      border-bottom: 1px solid var(--line);
      white-space: nowrap;
    }

    .data-table th.text-right { text-align: right; }

    .data-table td {
      padding: 12px 24px;
      border-bottom: 1px solid var(--line-soft);
      vertical-align: middle;
      color: var(--ink);
    }

    .data-table td.text-right { text-align: right; }
    .data-table tbody tr:last-child td { border-bottom: none; }
    .data-table tbody tr:hover { background: var(--surface-soft); cursor: default; }

    .status-dot {
      display: inline-block;
      width: 8px;
      height: 8px;
      border-radius: 50%;
    }

    .code-inline {
      display: inline-block;
      padding: 0 6px;
      background: var(--surface-soft);
      border: 1px solid var(--line-soft);
      border-radius: 4px;
      font-size: 11px;
      font-weight: 500;
      color: var(--ink);
      font-variant-numeric: tabular-nums;
      line-height: 1.5;
    }

    .metric {
      font-size: 12px;
      font-weight: 500;
      color: var(--ink);
      font-variant-numeric: tabular-nums;
    }
  `],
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

  protected formatAvg(v: number | null): string {
    if (v == null) return '—';
    return `${v.toFixed(0)} ms`;
  }
}