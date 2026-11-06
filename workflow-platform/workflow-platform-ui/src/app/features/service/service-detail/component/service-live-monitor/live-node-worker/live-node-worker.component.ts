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
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div
      class="node-worker"
      [class.node-worker--online]="isOnline()"
      [class.node-worker--offline]="!isOnline()"
      [class.node-worker--selected]="selected()"
      [class.node-worker--dimmed]="highlightedTopic() !== null && (worker().inFlightByTopic.get(highlightedTopic()!) ?? 0) === 0"
      [class.node-worker--hot]="isHot() && !isFull()"
      [class.node-worker--full]="isFull()"
      [class.node-worker--pulse]="pulseState()"
      (click)="onClick()"
      (keydown)="onKeydown($event)"
      role="button"
      tabindex="0"
      [attr.aria-label]="'Worker ' + worker().workerId + ', ' + statusLabel() + ', ' + worker().inFlight + ' jobs / ' + worker().maxJobs + ' slots'">
      @if (tokenState()) {
        <span class="job-token" aria-hidden="true"></span>
      }

      <div class="node-worker__identity">
        <div class="node-worker__type-row">
          <span class="node-type">Worker instance</span>
          <span
            class="status-pill"
            [class.status-pill--success]="statusLabel() === 'Processing' || statusLabel() === 'Idle'"
            [class.status-pill--warning]="statusLabel() === 'High load'"
            [class.status-pill--danger]="statusLabel() === 'At capacity'"
            [class.status-pill--muted]="statusLabel() === 'Offline'">
            <span class="status-pill__dot" aria-hidden="true"></span>
            {{ statusLabel() }}
          </span>
        </div>

        <div class="node-worker__header">
          <span class="status-dot" [class.status-dot--online]="isOnline()" aria-hidden="true"></span>
          <span class="node-worker__id" [title]="worker().workerId">{{ shortId() }}</span>
        </div>
      </div>

      <div class="worker-load">
        <div class="worker-load__summary">
          <span><strong>{{ worker().inFlight }}</strong> active</span>
          <span><strong>{{ availableSlots() }}</strong> free</span>
        </div>
        <div class="stack-bar" role="progressbar" [attr.aria-valuenow]="utilizationPct()" aria-valuemin="0" aria-valuemax="100">
          @for (segment of stackSegments(); track segment.topic) {
            <div class="stack-bar__segment"
                 [class.stack-bar__segment--highlighted]="isSegmentHighlighted(segment.topic)"
                 [style.background]="segment.color"
                 [style.flex]="segment.count"
                 [title]="segment.topic + ': ' + segment.count + ' active'"></div>
          }
          @if (availableSlots() > 0) {
            <div class="stack-bar__segment stack-bar__segment--empty" [style.flex]="availableSlots()" [title]="availableSlots() + ' available'"></div>
          }
          @if (availableSlots() === 0 && stackSegments().length === 0) {
            <div class="stack-bar__segment stack-bar__segment--empty" style="flex: 1"></div>
          }
        </div>
      </div>

      <div class="worker-activity">
        <span class="worker-activity__label">Last 60s</span>
        <span class="worker-activity__metrics">
          <strong>{{ worker().completed60s }}</strong> done
          @if (worker().failed60s > 0) {
            <span class="metric-failed">· {{ worker().failed60s }} failed</span>
          }
        </span>
      </div>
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

    .node-worker {
      position: relative;
      display: flex;
      flex-direction: column;
      gap: 12px;
      width: 190px;
      min-height: 118px;
      padding: 12px 14px;
      overflow: hidden;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 12px;
      cursor: pointer;
      user-select: none;
      transition: border-color 150ms ease, opacity 150ms ease, background-color 150ms ease;
    }

    .node-worker:hover { border-color: #a8b4c4; }
    .node-worker:focus-visible { outline: 2px solid var(--accent-ink, #b6430e); outline-offset: 3px; }

    .node-worker--online  { border-color: color-mix(in srgb, var(--success) 40%, var(--line)); }
    .node-worker--offline { opacity: 0.6; }
    .node-worker--selected { border-color: var(--ink-strong); background-color: var(--surface-soft); }
    .node-worker--dimmed { opacity: 0.35; }
    .node-worker--hot { border-color: var(--warning); }
    .node-worker--full { border-color: var(--danger); }

    .node-worker--pulse { animation: node-pulse 0.55s ease-out; }
    @keyframes node-pulse {
      0% { transform: scale(1); }
      45% { transform: scale(1.02); box-shadow: 0 0 0 4px rgba(20, 40, 75, 0.08); }
      100% { transform: scale(1); }
    }

    .job-token {
      position: absolute;
      top: -8px;
      left: 50%;
      z-index: 3;
      width: 6px;
      height: 6px;
      pointer-events: none;
      background: var(--ink-strong);
      border-radius: 50%;
      transform: translateX(-50%);
      animation: job-token-arrive 0.9s ease-out forwards;
    }
    @keyframes job-token-arrive {
      0% { top: -8px; opacity: 0; }
      25% { opacity: 1; }
      75% { top: 24px; opacity: 1; }
      100% { top: 35px; opacity: 0; }
    }

    .node-worker__identity { display: flex; flex-direction: column; gap: 6px; }
    .node-worker__type-row { display: flex; align-items: center; justify-content: space-between; gap: 8px; }

    .node-type { color: var(--muted); font-size: 9px; font-weight: 500; letter-spacing: 0.04em; text-transform: uppercase; }

    /* Status Pill */
    .status-pill {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      font-size: 10px;
      font-weight: 500;
      white-space: nowrap;
    }
    .status-pill__dot { width: 4px; height: 4px; border-radius: 50%; background: currentColor; flex-shrink: 0; }
    .status-pill--success { color: var(--success); }
    .status-pill--warning { color: var(--warning); }
    .status-pill--danger  { color: var(--danger); }
    .status-pill--muted   { color: var(--muted); }

    .node-worker__header { display: flex; align-items: center; gap: 6px; min-width: 0; }

    .status-dot { width: 8px; height: 8px; flex-shrink: 0; background: var(--muted); border-radius: 50%; }
    .status-dot--online { background: var(--success); }

    .node-worker__id {
      flex: 1;
      min-width: 0;
      overflow: hidden;
      color: var(--ink);
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      text-overflow: ellipsis;
      white-space: nowrap;
      font-variant-numeric: tabular-nums;
    }

    .worker-load { display: flex; flex-direction: column; gap: 6px; }
    .worker-load__summary {
      display: flex;
      align-items: center;
      justify-content: space-between;
      color: var(--muted);
      font-size: 10px;
    }
    .worker-load__summary strong { color: var(--ink); font-size: 12px; font-weight: 500; font-variant-numeric: tabular-nums; }

    .stack-bar { display: flex; height: 6px; overflow: hidden; background: var(--line-soft); border-radius: 999px; }
    .stack-bar__segment { min-width: 0; transition: flex 300ms ease, opacity 150ms ease; }
    .stack-bar__segment--empty { background: var(--line-soft); }
    .stack-bar__segment--highlighted { z-index: 1; filter: brightness(1.15); outline: 2px solid var(--surface); outline-offset: -2px; }

    .worker-activity { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
    .worker-activity__label { color: var(--muted); font-size: 9px; font-weight: 500; text-transform: uppercase; }
    .worker-activity__metrics { color: var(--muted); font-size: 10px; white-space: nowrap; }
    .worker-activity__metrics strong { color: var(--ink); font-weight: 500; font-variant-numeric: tabular-nums; }
    .metric-failed { color: var(--danger); font-weight: 500; }

    @media (prefers-reduced-motion: reduce) {
      .node-worker, .stack-bar__segment { transition: none; }
      .node-worker--pulse, .job-token { animation: none; }
    }
  `],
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
  protected readonly isHot = computed(() => this.worker().maxJobs > 0 && this.worker().inFlight / this.worker().maxJobs >= 0.8);
  protected readonly isFull = computed(() => this.worker().maxJobs > 0 && this.worker().inFlight >= this.worker().maxJobs);

  protected readonly availableSlots = computed(() => Math.max(0, this.worker().maxJobs - this.worker().inFlight));
  protected readonly utilizationPct = computed(() => {
    const w = this.worker();
    if (w.maxJobs <= 0) return 0;
    return Math.min(100, Math.max(0, (w.inFlight / w.maxJobs) * 100));
  });

  protected readonly statusLabel = computed(() => {
    if (!this.isOnline()) return 'Offline';
    if (this.isFull()) return 'At capacity';
    if (this.isHot()) return 'High load';
    if (this.isProcessing()) return 'Processing';
    return 'Idle';
  });

  protected readonly shortId = computed(() => {
    const id = this.worker().workerId ?? '';
    if (id.length <= 18) return id;
    return `${id.slice(0, 10)}…${id.slice(-5)}`;
  });

  protected readonly stackSegments = computed<StackSegment[]>(() => {
    const segments: StackSegment[] = [];
    this.worker().inFlightByTopic.forEach((count, topic) => {
      if (count > 0) segments.push({ color: topicColor(topic), count, topic });
    });
    return segments.sort((a, b) => b.count - a.count);
  });

  constructor() {
    effect(() => {
      const current = this.worker().inFlight;
      const previous = this.previousInFlight();
      if (current > previous) this.triggerJobReceivedAnimation();
      this.previousInFlight.set(current);
    });
  }

  protected isSegmentHighlighted(topic: string): boolean {
    return this.highlightedTopic() === topic;
  }

  protected onClick(): void {
    this.select.emit(this.selected() ? null : this.worker().workerId);
  }

  protected onKeydown(event: KeyboardEvent): void {
    if (event.key !== 'Enter' && event.key !== ' ') return;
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