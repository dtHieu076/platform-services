import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { HealthCheckResponse, ServiceCredentialListItemResponse } from '../../../models';
import { WorkerSnapshot } from '../../../worker-status.store';
import { WorkerLiveDetailPanelComponent } from '../worker-live-detail-panel/worker-live-detail-panel.component';

export interface SidebarWorkerItem {
  readonly workerId: string;
  readonly lastHeartbeat: string | null;
}

@Component({
  selector: 'app-service-sidebar',
  standalone: true,
  imports: [CommonModule, DateRelativePipe, WorkerLiveDetailPanelComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <aside class="sidebar">
      @if (selectedWorker(); as sw) {
        <app-worker-live-detail-panel [worker]="sw" [serviceId]="sw.serviceId" (close)="closeWorkerPanel.emit()" />
      } @else {
        <!-- Credentials -->
        <section class="panel">
          <header class="panel__header">
            <h4 class="panel__title">Credentials</h4>
            <button type="button" class="link-action" (click)="viewAllCredentials.emit()">
              Xem tất cả
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                   stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M9 18l6-6-6-6" />
              </svg>
            </button>
          </header>
          <div class="panel__body">
            <div class="stat-row">
              <span class="stat-row__label">Đang hoạt động</span>
              <span class="stat-row__value">{{ activeCredentials().length }}</span>
            </div>
            @if (expiringSoon().length > 0) {
              <div class="stat-row stat-row--warn">
                <span class="stat-row__label">Sắp hết hạn (7 ngày)</span>
                <span class="stat-row__value">{{ expiringSoon().length }}</span>
              </div>
            }

            @for (cred of topCredentials(); track cred.id) {
              <div class="cred-item">
                <div class="cred-item__head">
                  <span class="code-inline">{{ cred.apiKeyPrefix }}</span>
                  <span class="cred-item__label">{{ cred.label || '(không nhãn)' }}</span>
                </div>
                <div class="cred-item__meta">
                  @if (cred.lastUsedAt) {
                    <span class="dim">Dùng {{ cred.lastUsedAt | dateRelative }}</span>
                  } @else {
                    <span class="dim">Chưa dùng</span>
                  }
                  @if (cred.useCount24h > 0) {
                    <span class="dim-sep">·</span>
                    <span class="dim">{{ cred.useCount24h | number }} auth/24h</span>
                  }
                </div>
              </div>
            }
          </div>
        </section>

        <!-- Workers -->
        <section class="panel">
          <header class="panel__header">
            <h4 class="panel__title">Workers ({{ workers().length }})</h4>
            <button type="button" class="link-action" (click)="viewAllWorkers.emit()">
              Tất cả
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                   stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M9 18l6-6-6-6" />
              </svg>
            </button>
          </header>
          <div class="panel__body">
            @for (w of topWorkers(); track w.workerId) {
              <button type="button" class="worker-row" (click)="viewWorker.emit(w.workerId)">
                <span class="code-inline">{{ w.workerId }}</span>
                @if (w.lastHeartbeat) {
                  <span class="dim">{{ w.lastHeartbeat | dateRelative }}</span>
                }
              </button>
            } @empty {
              <div class="empty-mini">Không có worker nào</div>
            }
          </div>
        </section>

        <!-- Health Checks -->
        <section class="panel">
          <header class="panel__header">
            <h4 class="panel__title">Health Checks</h4>
          </header>
          <div class="panel__body">
            @if (healthTrend().length > 0) {
              <div class="sparkline">
                @for (point of healthTrend(); track $index) {
                  <div
                    class="sparkline__bar"
                    [class.sparkline__bar--up]="point.status === 'up'"
                    [class.sparkline__bar--down]="point.status !== 'up'"
                    [style.height.%]="point.height"></div>
                }
              </div>
            }
            @for (h of recentHealthChecks(); track h.id) {
              <div class="health-row">
                <span
                  class="status-dot"
                  [class.status-dot--up]="h.status === 'up'"
                  [class.status-dot--degraded]="h.status === 'degraded'"
                  aria-hidden="true"></span>
                <span class="time-cell">{{ h.checkedAt | dateRelative }}</span>
                <span class="health-row__latency">{{ h.latencyMs !== null ? h.latencyMs + 'ms' : '—' }}</span>
              </div>
            } @empty {
              <div class="empty-mini">Chưa có dữ liệu</div>
            }
          </div>
        </section>
      }
    </aside>
  `,
  styles: [`
    :host {
      --ink:           #15243b;
      --ink-strong:    #14284b;
      --muted:         #637083;
      --accent-ink:    #b6430e;
      --line:          #dce2e9;
      --line-soft:     #e9edf2;
      --surface:       #ffffff;
      --surface-soft:  #f8fafc;
      --success:       #047857;
      --danger:        #b91c1c;
      --warning:       #92400e;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      --easing:       cubic-bezier(0.16, 1, 0.3, 1);
      display: block;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .sidebar {
      display: flex;
      flex-direction: column;
      gap: 16px;
    }

    /* Card */
    .panel {
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 16px;
      overflow: hidden;
    }

    .panel__header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 14px 20px;
      border-bottom: 1px solid var(--line-soft);
    }

    .panel__title {
      margin: 0;
      font-size: 13px;
      font-weight: 500;
      text-transform: none;
      letter-spacing: 0;
      color: var(--ink);
      line-height: 1.4;
    }

    .panel__body {
      padding: 16px 20px;
      display: flex;
      flex-direction: column;
      gap: 12px;
    }

    /* Stats */
    .stat-row {
      display: flex;
      justify-content: space-between;
      align-items: baseline;
      font-size: 12px;
      line-height: 1.7;
    }
    .stat-row__label { color: var(--muted); }
    .stat-row__value { font-weight: 500; color: var(--ink); font-variant-numeric: tabular-nums; }
    .stat-row--warn .stat-row__label,
    .stat-row--warn .stat-row__value { color: var(--warning); }

    /* Credentials */
    .cred-item {
      display: flex;
      flex-direction: column;
      gap: 4px;
      padding: 8px 0;
      border-top: 1px solid var(--line-soft);
    }
    .cred-item__head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
    .cred-item__label { font-size: 12px; color: var(--ink); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .cred-item__meta { display: flex; align-items: center; gap: 6px; font-size: 11px; }

    /* Workers */
    .worker-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 8px;
      padding: 6px 0;
      background: transparent;
      border: 0;
      border-radius: 4px;
      font-family: inherit;
      text-align: left;
      width: 100%;
      cursor: pointer;
      transition: opacity 120ms var(--easing);
    }
    .worker-row:hover { opacity: 0.75; }
    .worker-row:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; }

    /* Health */
    .sparkline {
      display: flex;
      align-items: flex-end;
      gap: 2px;
      height: 32px;
      margin-bottom: 8px;
      padding: 4px 0;
    }
    .sparkline__bar {
      flex: 1;
      min-height: 4px;
      border-radius: 2px 2px 0 0;
      transition: height 200ms var(--easing);
    }
    .sparkline__bar--up { background: var(--success); }
    .sparkline__bar--down { background: var(--danger); }

    .health-row {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 11px;
      line-height: 1.7;
    }
    .health-row__latency {
      margin-left: auto;
      font-weight: 500;
      color: var(--ink);
      font-variant-numeric: tabular-nums;
    }

    /* Shared */
    .status-dot {
      display: inline-block;
      width: 6px;
      height: 6px;
      border-radius: 50%;
      flex-shrink: 0;
      background: var(--muted);
    }
    .status-dot--up { background: var(--success); }
    .status-dot--degraded { background: var(--warning); }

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
      max-width: 140px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .dim { font-size: 11px; color: var(--muted); white-space: nowrap; }
    .dim-sep { color: var(--line); font-size: 11px; }

    .time-cell {
      flex: 1;
      font-size: 11px;
      color: var(--muted);
      font-variant-numeric: tabular-nums;
    }

    .empty-mini {
      padding: 12px 0;
      text-align: center;
      font-size: 12px;
      color: var(--muted);
    }

    .link-action {
      display: inline-flex;
      align-items: center;
      gap: 2px;
      padding: 0;
      background: transparent;
      border: 0;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      color: var(--accent-ink);
      cursor: pointer;
      line-height: 1.7;
    }
    .link-action svg { width: 12px; height: 12px; }
    .link-action:hover { text-decoration: underline; text-underline-offset: 4px; }
    .link-action:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; border-radius: 4px; }
  `],
})
export class ServiceSidebarComponent {
  readonly credentials = input<ServiceCredentialListItemResponse[]>([]);
  readonly workers = input<SidebarWorkerItem[]>([]);
  readonly healthChecks = input<HealthCheckResponse[]>([]);
  readonly selectedWorker = input<WorkerSnapshot | null>(null);

  readonly viewAllCredentials = output<void>();
  readonly viewWorker = output<string>();
  readonly viewAllWorkers = output<void>();
  readonly closeWorkerPanel = output<void>();

  protected readonly activeCredentials = computed(() =>
    this.credentials().filter((c) => !c.revokedAt),
  );

  protected readonly topCredentials = computed(() => this.activeCredentials().slice(0, 3));

  protected readonly expiringSoon = computed(() => {
    const now = Date.now();
    const sevenDays = 7 * 24 * 60 * 60 * 1000;
    return this.activeCredentials().filter((c) => {
      if (!c.expiresAt) return false;
      const t = new Date(c.expiresAt).getTime();
      return t > now && t - now < sevenDays;
    });
  });

  protected readonly topWorkers = computed(() => this.workers().slice(0, 5));

  protected readonly recentHealthChecks = computed(() => this.healthChecks().slice(0, 5));

  protected readonly healthTrend = computed(() => {
    const list = this.recentHealthChecks();
    if (list.length === 0) return [];
    return [...list].reverse().map((h) => ({
      height: Math.min(100, Math.max(10, (h.latencyMs ?? 100) / 10)),
      status: h.status,
    }));
  });
}