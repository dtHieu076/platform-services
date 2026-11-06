import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { CommonModule } from '@angular/common';

import { LiveStatsCore, LiveStatsTopicRef } from '../../../../models';
import { topicColor } from '../../../utils/topic-color.util';

@Component({
  selector: 'app-live-node-core',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div
      class="node-core"
      [class.node-core--processing]="isProcessing()"
      [class.node-core--hot]="isHot() && !isFull()"
      [class.node-core--full]="isFull()">
      <div class="node-core__identity">
        <div class="node-core__type-row">
          <span class="node-type">Service</span>

          <span
            class="status-pill"
            [class.status-pill--success]="statusLabel() === 'Healthy'"
            [class.status-pill--warning]="statusLabel() === 'High load'"
            [class.status-pill--danger]="statusLabel() === 'At capacity'"
            [class.status-pill--muted]="statusLabel() === 'Offline'">
            <span class="status-pill__dot" aria-hidden="true"></span>
            {{ statusLabel() }}
          </span>
        </div>

        <div class="node-core__header">
          <span class="status-dot" [class.status-dot--online]="core().workerOnlineCount > 0" aria-hidden="true"></span>
          <span class="node-core__title" [title]="serviceName()">{{ serviceName() }}</span>
        </div>
      </div>

      <div class="node-core__stats">
        <div class="stat">
          <span class="stat__value">{{ core().workerOnlineCount }}</span>
          <span class="stat__label">Online workers</span>
        </div>
        <div class="stat">
          <span class="stat__value">{{ core().totalInFlight }} active</span>
          <span class="stat__label">{{ availableSlots() }} slots free</span>
        </div>
        <div class="stat">
          <span class="stat__value">{{ completed60s() }}</span>
          <span class="stat__label">Completed / 60s</span>
        </div>
      </div>

      <div class="capacity">
        <div class="capacity__header">
          <span>Capacity</span>
          <strong>{{ capacityPct() | number: '1.0-0' }}%</strong>
        </div>
        <div class="capacity-bar" role="progressbar" [attr.aria-valuenow]="capacityPct()" aria-valuemin="0" aria-valuemax="100">
          <div
            class="capacity-bar__fill"
            [class.capacity-bar__fill--warn]="isHot() && !isFull()"
            [class.capacity-bar__fill--danger]="isFull()"
            [style.width.%]="capacityPct()"></div>
        </div>
      </div>

      <div class="queue-summary">
        <div class="queue-summary__item">
          <span class="queue-summary__label">Queue</span>
          <strong>{{ core().pendingJobs }} pending</strong>
        </div>
        <div class="queue-summary__item">
          <span class="queue-summary__label">Oldest pending</span>
          <strong>{{ formatAge(core().oldestPendingCreatedAt) }}</strong>
        </div>
      </div>

      @if (visibleTopics().length > 0) {
        <div class="node-core__topics">
          <span class="topics-label">Listening:</span>
          @for (topic of visibleTopics(); track topic.topicId) {
            <span class="topic-chip" [style.--topic-color]="colorOf(topic.topicName)" [title]="topic.topicName">
              {{ topic.topicName }}
            </span>
          }
          @if (remainingTopicCount() > 0) {
            <span class="topic-more" [title]="remainingTopicCount() + ' additional topics'">
              +{{ remainingTopicCount() }}
            </span>
          }
        </div>
      }
    </div>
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
      --success:       #047857;
      --danger:        #b91c1c;
      --warning:       #92400e;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      display: block;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .node-core {
      position: relative;
      display: flex;
      flex-direction: column;
      gap: 14px;
      width: min(360px, 100%);
      min-width: 300px;
      padding: 18px 20px;
      overflow: hidden;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 16px;
      transition: border-color 200ms ease;
    }

    .node-core--hot { border-color: var(--warning); }
    .node-core--full { border-color: var(--danger); }

    .node-core__identity { display: flex; flex-direction: column; gap: 6px; }
    .node-core__type-row { display: flex; align-items: center; justify-content: space-between; gap: 12px; }

    .node-type {
      color: var(--muted);
      font-size: 10px;
      font-weight: 500;
      letter-spacing: 0.04em;
      text-transform: uppercase;
    }

    /* Status Pill (dot + text) */
    .status-pill {
      display: inline-flex;
      align-items: center;
      gap: 5px;
      font-size: 11px;
      font-weight: 500;
      white-space: nowrap;
    }
    .status-pill__dot {
      width: 5px;
      height: 5px;
      border-radius: 50%;
      background: currentColor;
      flex-shrink: 0;
    }
    .status-pill--success { color: var(--success); }
    .status-pill--warning { color: var(--warning); }
    .status-pill--danger  { color: var(--danger); }
    .status-pill--muted   { color: var(--muted); }

    .node-core__header { display: flex; align-items: center; gap: 8px; min-width: 0; }

    .status-dot {
      width: 8px;
      height: 8px;
      flex-shrink: 0;
      background: var(--line);
      border-radius: 50%;
    }
    .status-dot--online { background: var(--success); }

    .node-core__title {
      overflow: hidden;
      color: var(--ink);
      font-size: 16px;
      font-weight: 500;
      line-height: 1.4;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .node-core__stats {
      display: grid;
      grid-template-columns: repeat(3, minmax(0, 1fr));
      gap: 12px;
      padding: 12px 0;
      border-top: 1px solid var(--line-soft);
      border-bottom: 1px solid var(--line-soft);
    }

    .stat { display: flex; flex-direction: column; gap: 4px; min-width: 0; }

    .stat__value {
      overflow: hidden;
      color: var(--ink);
      font-size: 14px;
      font-weight: 500;
      font-variant-numeric: tabular-nums;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .stat__label {
      color: var(--muted);
      font-size: 10px;
      font-weight: 400;
      letter-spacing: 0;
    }

    .capacity { display: flex; flex-direction: column; gap: 6px; }
    .capacity__header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      color: var(--muted);
      font-size: 11px;
      font-weight: 500;
    }
    .capacity__header strong { color: var(--ink); font-variant-numeric: tabular-nums; }

    .capacity-bar { height: 6px; overflow: hidden; background: var(--line-soft); border-radius: 999px; }
    .capacity-bar__fill {
      height: 100%;
      background: var(--ink-strong);
      border-radius: inherit;
      transition: width 300ms ease, background-color 200ms ease;
    }
    .capacity-bar__fill--warn { background: var(--warning); }
    .capacity-bar__fill--danger { background: var(--danger); }

    .queue-summary { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px; }
    .queue-summary__item {
      display: flex;
      flex-direction: column;
      gap: 3px;
      padding: 8px 10px;
      background: var(--surface-soft);
      border-radius: 7px;
    }
    .queue-summary__item strong { color: var(--ink); font-size: 12px; font-weight: 500; font-variant-numeric: tabular-nums; }
    .queue-summary__label { color: var(--muted); font-size: 10px; font-weight: 400; }

    .node-core__topics { display: flex; flex-wrap: wrap; align-items: center; gap: 6px; }
    .topics-label { color: var(--muted); font-size: 10px; font-weight: 500; }

    .topic-chip {
      display: inline-flex;
      max-width: 105px;
      padding: 2px 6px;
      overflow: hidden;
      color: var(--ink);
      font-size: 10px;
      font-weight: 500;
      text-overflow: ellipsis;
      white-space: nowrap;
      background: color-mix(in srgb, var(--topic-color) 10%, white);
      border: 1px solid color-mix(in srgb, var(--topic-color) 30%, white);
      border-radius: 4px;
    }

    .topic-more { color: var(--muted); font-size: 10px; font-weight: 500; }

    @media (prefers-reduced-motion: reduce) {
      .node-core, .capacity-bar__fill { transition: none; }
    }
  `],
})
export class LiveNodeCoreComponent {
  readonly serviceName = input.required<string>();
  readonly core = input.required<LiveStatsCore>();
  readonly listenedTopics = input<readonly LiveStatsTopicRef[]>([]);
  readonly completed60s = input<number>(0);

  protected readonly capacityPct = computed(() => {
    const core = this.core();
    if (core.totalCapacity <= 0) return 0;
    return Math.min(100, Math.max(0, (core.totalInFlight / core.totalCapacity) * 100));
  });

  protected readonly availableSlots = computed(() => {
    const core = this.core();
    return Math.max(0, core.totalCapacity - core.totalInFlight);
  });

  protected readonly isProcessing = computed(() => this.core().totalInFlight > 0);
  protected readonly isHot = computed(() => this.capacityPct() >= 80);
  protected readonly isFull = computed(() => this.core().totalCapacity > 0 && this.core().totalInFlight >= this.core().totalCapacity);

  protected readonly statusLabel = computed(() => {
    const core = this.core();
    if (core.workerOnlineCount <= 0) return 'Offline';
    if (this.isFull()) return 'At capacity';
    if (this.isHot()) return 'High load';
    return 'Healthy';
  });

  protected readonly visibleTopics = computed(() => this.listenedTopics().slice(0, 3));
  protected readonly remainingTopicCount = computed(() => Math.max(0, this.listenedTopics().length - this.visibleTopics().length));

  protected colorOf(topicName: string): string {
    return topicColor(topicName);
  }

  protected formatAge(value: string | null): string {
    if (!value) return '—';
    const timestamp = Date.parse(value);
    if (!Number.isFinite(timestamp)) return '—';
    const seconds = Math.max(0, Math.floor((Date.now() - timestamp) / 1000));
    if (seconds < 60) return `${seconds}s`;
    const minutes = Math.floor(seconds / 60);
    if (minutes < 60) return `${minutes}m`;
    return `${Math.floor(minutes / 60)}h`;
  }
}