import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { RecentFailureItemResponse } from '../../../models';

@Component({
  selector: 'app-service-failures-panel',
  standalone: true,
  imports: [CommonModule, RouterLink, DateRelativePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel" aria-label="Lỗi gần đây của service">
      <header class="panel__header">
        <div class="panel__title-group">
          <h3 class="panel__title">Lỗi gần đây (24h)</h3>
          <p class="panel__hint">Các job thất bại trong 24 giờ qua</p>
        </div>
        @if (failures().length > 0) {
          <span class="count-badge">{{ failures().length }} bản ghi</span>
        }
      </header>

      <div class="panel__body">
        @if (loading()) {
          <div class="state-card state-card--loading">
            <div class="spinner spinner--sm"></div>
            <p>Đang tải...</p>
          </div>
        } @else if (failures().length === 0) {
          <div class="state-card state-card--empty">
            <svg class="empty-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                 stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M5 13l4 4L19 7" />
            </svg>
            <p>Không có lỗi nào trong 24h qua</p>
          </div>
        } @else {
          <ul class="failure-list">
            @for (item of failures(); track item.jobId) {
              <li class="failure-item">
                <div class="failure-item__head">
                  <span class="code-inline">{{ item.topicName || '—' }}</span>
                  @if (item.elementName || item.elementId) {
                    <span class="dim">{{ item.elementName || item.elementId }}</span>
                  }
                  <span class="time-cell">{{ item.completedAt | dateRelative }}</span>
                </div>

                <pre class="code-block code-block--error">{{ truncateError(item.errorMessage) }}</pre>

                <div class="failure-item__actions">
                  <a
                    class="link-action"
                    [routerLink]="['/process-instances', item.processInstanceId]"
                    [queryParams]="{ jobId: item.jobId }">
                    Xem instance
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                         stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                      <path d="M9 18l6-6-6-6" />
                    </svg>
                  </a>
                </div>
              </li>
            }
          </ul>
        }
      </div>
    </section>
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
      --danger:        #b91c1c;
      --danger-soft:   #fee2e2;
      --danger-border: #f0caca;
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
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      gap: 16px;
      padding: 20px 24px;
      border-bottom: 1px solid var(--line-soft);
      flex-wrap: wrap;
    }

    .panel__title-group { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }

    .panel__title {
      margin: 0;
      font-family: var(--font-sans);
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

    .count-badge {
      display: inline-flex;
      align-items: center;
      height: 20px;
      padding: 0 8px;
      background: var(--surface-soft);
      border: 1px solid var(--line-soft);
      border-radius: 4px;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      color: var(--muted);
      font-variant-numeric: tabular-nums;
      white-space: nowrap;
    }

    /* States */
    .state-card {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 12px;
      padding: 32px 20px;
      text-align: center;
    }
    .state-card p { margin: 0; font-size: 13px; color: var(--muted); line-height: 1.7; }
    .empty-icon { width: 28px; height: 28px; color: var(--muted); opacity: 0.5; }

    .spinner {
      border: 2px solid var(--line-soft);
      border-top-color: var(--ink-strong);
      border-radius: 50%;
      animation: spin 0.8s linear infinite;
    }
    .spinner--sm { width: 18px; height: 18px; }
    @keyframes spin { to { transform: rotate(360deg); } }

    /* List */
    .failure-list {
      list-style: none;
      margin: 0;
      padding: 0;
      display: flex;
      flex-direction: column;
      gap: 12px;
    }

    .failure-item {
      display: flex;
      flex-direction: column;
      gap: 8px;
      padding: 14px 16px;
      background: var(--surface);
      border: 1px solid var(--danger-border);
      border-left: 3px solid var(--danger);
      border-radius: 7px;
    }

    .failure-item__head {
      display: flex;
      align-items: center;
      gap: 10px;
      flex-wrap: wrap;
    }

    .failure-item__actions { margin-top: 4px; }

    .code-inline {
      display: inline-block;
      padding: 0 6px;
      background: var(--surface-soft);
      border: 1px solid var(--line-soft);
      border-radius: 4px;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      color: var(--ink);
      font-variant-numeric: tabular-nums;
      line-height: 1.5;
    }

    .dim {
      font-size: 11px;
      color: var(--muted);
    }

    .time-cell {
      margin-left: auto;
      font-size: 11px;
      color: var(--danger);
      font-weight: 500;
      font-variant-numeric: tabular-nums;
      white-space: nowrap;
    }

    .code-block {
      margin: 0;
      padding: 10px 12px;
      background: var(--surface-soft);
      border: 1px solid var(--line);
      border-radius: 7px;
      font-family: var(--font-sans);
      font-size: 11px;
      line-height: 1.7;
      color: var(--ink);
      font-variant-numeric: tabular-nums;
      white-space: pre-wrap;
      word-break: break-word;
      max-height: 120px;
      overflow-y: auto;
    }

    .code-block--error {
      background: var(--danger-soft);
      border-color: var(--danger-border);
      color: var(--danger);
    }

    .link-action {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      padding: 0;
      background: transparent;
      border: 0;
      font-family: var(--font-sans);
      font-size: 12px;
      font-weight: 500;
      color: var(--accent-ink);
      text-decoration: none;
      cursor: pointer;
    }
    .link-action svg { width: 12px; height: 12px; }
    .link-action:hover { text-decoration: underline; text-underline-offset: 4px; }
    .link-action:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; border-radius: 4px; }
  `],
})
export class ServiceFailuresPanelComponent {
  readonly failures = input.required<RecentFailureItemResponse[]>();
  readonly loading = input<boolean>(false);

  protected truncateError(value: string | null): string {
    if (!value) return '—';
    return value.length > 200 ? value.slice(0, 200) + '…' : value;
  }
}