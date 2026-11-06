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
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <aside class="detail-panel" role="dialog" aria-label="Chi tiết pod">
      <header class="detail-panel__header">
        <div>
          <h3 class="detail-panel__title">Chi tiết pod</h3>
          <p class="detail-panel__subtitle">Thông tin chi tiết worker instance</p>
        </div>
        <button type="button" class="icon-btn" (click)="onClose()" aria-label="Đóng">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M6 18L18 6M6 6l12 12" />
          </svg>
        </button>
      </header>

      <div class="detail-panel__body">
        <section class="detail-section">
          <div class="detail-section__head">
            <span class="status-dot" [class.online]="isOnline()" aria-hidden="true"></span>
            <span class="detail-section__worker-id" [title]="worker().workerId">{{ worker().workerId }}</span>
          </div>
          <div class="worker-meta">
            @if (worker().version) { <span>v{{ worker().version }}</span> }
            @if (worker().zone) { <span>{{ worker().zone }}</span> }
            <span>Uptime {{ uptimeLabel() }}</span>
          </div>
        </section>

        <section class="detail-section">
          <h4 class="detail-section__label">Current runtime</h4>
          <dl class="detail-list">
            <dt>Active jobs</dt>
            <dd>{{ worker().inFlight }} / {{ worker().maxJobs }}</dd>
            <dt>Available slots</dt>
            <dd>{{ availableSlots() }}</dd>
            <dt>Utilization</dt>
            <dd>{{ utilizationPct() | number: '1.0-0' }}%</dd>
            <dt>Oldest active</dt>
            <dd>{{ oldestActiveLabel() }}</dd>
            <dt>Last heartbeat</dt>
            <dd>{{ worker().lastHeartbeat | dateRelative }}</dd>
          </dl>
        </section>

        <section class="detail-section">
          <h4 class="detail-section__label">Active jobs by topic</h4>
          @if (topicBreakdown().length === 0) {
            <div class="empty-mini">Không có job nào</div>
          } @else {
            <ul class="topic-list">
              @for (entry of topicBreakdown(); track entry.topic) {
                <li class="topic-list__item">
                  <span class="dot" [style.background]="entry.color" aria-hidden="true"></span>
                  <span class="topic-list__name">{{ entry.topic }}</span>
                  <span class="topic-list__count">{{ entry.count }}</span>
                </li>
              }
            </ul>
          }
        </section>

        <section class="detail-section">
          <h4 class="detail-section__label">Last 60 seconds</h4>
          <div class="metrics-grid">
            <div class="metric-card">
              <span>Completed</span>
              <strong>{{ worker().completed60s }}</strong>
            </div>
            <div class="metric-card" [class.metric-card--danger]="worker().failed60s > 0">
              <span>Failed</span>
              <strong>{{ worker().failed60s }}</strong>
            </div>
            <div class="metric-card">
              <span>Avg duration</span>
              <strong>{{ formatMetricDuration(worker().avgDurationMs60s) }}</strong>
            </div>
            <div class="metric-card">
              <span>P95 duration</span>
              <strong>{{ formatMetricDuration(worker().p95DurationMs60s) }}</strong>
            </div>
          </div>
        </section>

        <section class="detail-section">
          <h4 class="detail-section__label">Assigned topics</h4>
          <div class="topic-chips">
            @for (topic of worker().topics; track topic) {
              <span class="topic-chip" [style.background]="topicColor(topic)">{{ topic }}</span>
            } @empty {
              <span class="empty-mini">Không có</span>
            }
          </div>
        </section>

        <section class="detail-section">
          <h4 class="detail-section__label">Unresolved incidents</h4>
          @if (worker().unresolvedIncidentCount === 0) {
            <div class="empty-mini">No unresolved incidents</div>
          } @else {
            <div class="incident-summary">
              <strong>{{ worker().unresolvedIncidentCount }}</strong>
              <span>incident(s) require attention</span>
            </div>
            <div class="incident-links">
              @for (incidentId of worker().recentIncidentIds; track incidentId) {
                <a [routerLink]="['/incidents', incidentId]">{{ incidentId }}</a>
              }
            </div>
          }
        </section>
      </div>
    </aside>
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
      --danger-soft:   #fee2e2;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      display: block;
      height: 100%;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .detail-panel {
      display: flex;
      flex-direction: column;
      height: 100%;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 16px;
      overflow: hidden;
    }

    .detail-panel__header {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      gap: 16px;
      padding: 20px 24px;
      border-bottom: 1px solid var(--line-soft);
      flex-shrink: 0;
    }

    .detail-panel__title {
      margin: 0;
      font-family: var(--font-sans);
      font-size: 15px;
      font-weight: 500;
      line-height: 1.4;
      color: var(--ink);
    }

    .detail-panel__subtitle {
      margin: 4px 0 0;
      font-size: 11px;
      color: var(--muted);
      line-height: 1.7;
    }

    .icon-btn {
      display: grid;
      place-items: center;
      width: 30px;
      height: 30px;
      padding: 0;
      border: 0;
      background: transparent;
      border-radius: 7px;
      color: var(--muted);
      cursor: pointer;
      transition: background 150ms ease, color 150ms ease;
    }
    .icon-btn svg { width: 16px; height: 16px; }
    .icon-btn:hover { background: var(--surface-soft); color: var(--ink); }
    .icon-btn:focus-visible { outline: 2px solid var(--accent-ink, #b6430e); outline-offset: 3px; }

    .detail-panel__body {
      padding: 20px 24px;
      display: flex;
      flex-direction: column;
      gap: 24px;
      overflow-y: auto;
    }

    .detail-section { display: flex; flex-direction: column; gap: 8px; }
    .detail-section__head { display: flex; align-items: center; gap: 8px; }

    .detail-section__worker-id {
      font-family: var(--font-sans);
      font-size: 12px;
      font-weight: 500;
      color: var(--ink);
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      font-variant-numeric: tabular-nums;
    }

    .detail-section__label {
      margin: 0;
      font-size: 12px;
      font-weight: 500;
      color: var(--ink);
      padding-bottom: 6px;
      border-bottom: 1px solid var(--line-soft);
    }

    .status-dot { width: 8px; height: 8px; border-radius: 50%; background: var(--muted); }
    .status-dot.online { background: var(--success); }

    .worker-meta { display: flex; flex-wrap: wrap; gap: 6px; }
    .worker-meta span {
      padding: 2px 8px;
      color: var(--muted);
      font-size: 10px;
      font-weight: 500;
      background: var(--surface-soft);
      border: 1px solid var(--line-soft);
      border-radius: 4px;
    }

    .detail-list {
      display: grid;
      grid-template-columns: 1fr auto;
      gap: 6px 12px;
      margin: 0;
      font-size: 12px;
      line-height: 1.7;
    }
    .detail-list dt { color: var(--muted); }
    .detail-list dd { margin: 0; font-weight: 500; color: var(--ink); text-align: right; font-variant-numeric: tabular-nums; }

    .topic-list { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 6px; }
    .topic-list__item { display: flex; align-items: center; gap: 8px; padding: 6px 10px; background: var(--surface-soft); border-radius: 7px; font-size: 12px; }
    .topic-list__name { flex: 1; font-family: var(--font-sans); color: var(--ink); font-variant-numeric: tabular-nums; }
    .topic-list__count { font-weight: 500; color: var(--ink); font-variant-numeric: tabular-nums; }

    .metrics-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px; }
    .metric-card {
      display: flex;
      flex-direction: column;
      gap: 4px;
      padding: 10px;
      background: var(--surface-soft);
      border: 1px solid var(--line-soft);
      border-radius: 7px;
    }
    .metric-card span { color: var(--muted); font-size: 10px; font-weight: 500; }
    .metric-card strong { color: var(--ink); font-size: 13px; font-weight: 500; font-variant-numeric: tabular-nums; }
    .metric-card--danger { background: var(--danger-soft); border-color: color-mix(in srgb, var(--danger) 20%, white); }
    .metric-card--danger strong { color: var(--danger); }

    .topic-chips { display: flex; flex-wrap: wrap; gap: 6px; }
    .topic-chip { display: inline-flex; padding: 2px 8px; border-radius: 4px; color: #ffffff; font-size: 11px; font-weight: 500; }

    .empty-mini { font-size: 12px; color: var(--muted); }

    .incident-summary {
      display: flex;
      align-items: baseline;
      gap: 6px;
      padding: 10px;
      color: var(--danger);
      background: var(--danger-soft);
      border: 1px solid color-mix(in srgb, var(--danger) 20%, white);
      border-radius: 7px;
    }
    .incident-summary strong { font-size: 16px; font-weight: 500; }
    .incident-summary span { font-size: 11px; }

    .incident-links { display: flex; flex-direction: column; gap: 6px; margin-top: 8px; }
    .incident-links a {
      overflow: hidden;
      color: var(--ink-strong);
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      text-overflow: ellipsis;
      white-space: nowrap;
      text-decoration: none;
      font-variant-numeric: tabular-nums;
    }
    .incident-links a:hover { text-decoration: underline; }

    .dot { width: 6px; height: 6px; border-radius: 50%; flex-shrink: 0; }
  `],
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
    if (!startedAt) return '—';
    return this.formatDuration(Date.now() - Date.parse(startedAt));
  });

  protected readonly oldestActiveLabel = computed(() => {
    const lockedAt = this.worker().oldestActiveLockedAt;
    if (!lockedAt) return '—';
    return this.formatDuration(Date.now() - Date.parse(lockedAt));
  });

  protected formatMetricDuration(value: number | null): string {
    if (value === null) return '—';
    if (value < 1000) return `${Math.round(value)} ms`;
    return `${(value / 1000).toFixed(2)} s`;
  }

  private formatDuration(milliseconds: number): string {
    if (!Number.isFinite(milliseconds) || milliseconds < 0) return '—';
    const seconds = Math.floor(milliseconds / 1000);
    if (seconds < 60) return `${seconds}s`;
    const minutes = Math.floor(seconds / 60);
    if (minutes < 60) return `${minutes}m ${seconds % 60}s`;
    const hours = Math.floor(minutes / 60);
    const remainingMinutes = minutes % 60;
    if (hours < 24) return `${hours}h ${remainingMinutes}m`;
    const days = Math.floor(hours / 24);
    return `${days}d ${hours % 24}h`;
  }

  protected readonly availableSlots = computed(() => Math.max(0, this.worker().maxJobs - this.worker().inFlight));
  protected readonly utilizationPct = computed(() => {
    const worker = this.worker();
    if (worker.maxJobs <= 0) return 0;
    return Math.min(100, Math.max(0, (worker.inFlight / worker.maxJobs) * 100));
  });

  protected onClose(): void {
    this.close.emit();
  }
}