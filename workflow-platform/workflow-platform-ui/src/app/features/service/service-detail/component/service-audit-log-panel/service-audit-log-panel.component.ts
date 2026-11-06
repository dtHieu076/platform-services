import {
  ChangeDetectionStrategy,
  Component,
  OnDestroy,
  computed,
  inject,
  signal,
  input,
  effect,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { Subject, finalize, takeUntil } from 'rxjs';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { AuditLogService } from '../../../../audit/services/audit-log.service';
import { AuditLogResponse } from '../../../../audit/models';

@Component({
  selector: 'app-service-audit-log-panel',
  standalone: true,
  imports: [CommonModule, DateRelativePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel" aria-label="Lịch sử thao tác trên service">
      <header class="panel__header">
        <div class="panel__title-group">
          <h3 class="panel__title">Lịch sử thao tác</h3>
          <p class="panel__hint">Các thay đổi được ghi nhận bởi hệ thống audit</p>
        </div>
        @if (totalItems() > 0) {
          <span class="count-badge">{{ totalItems() }} bản ghi</span>
        }
      </header>

      <div class="panel__body">
        @if (loading()) {
          <div class="state-card state-card--loading">
            <div class="spinner spinner--sm"></div>
            <p>Đang tải...</p>
          </div>
        } @else if (error()) {
          <div class="state-card state-card--error">
            <p>{{ error() }}</p>
          </div>
        } @else if (items().length === 0) {
          <div class="state-card state-card--empty">
            <svg class="empty-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                 stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" />
            </svg>
            <p>Chưa có thao tác nào được ghi nhận</p>
          </div>
        } @else {
          <ul class="audit-list">
            @for (item of items(); track item.id) {
              <li class="audit-item">
                <div class="audit-item__head">
                  <span class="audit-item__action">{{ item.action }}</span>
                  <span class="time-cell">{{ item.createdAt | dateRelative }}</span>
                </div>

                <div class="audit-item__meta">
                  <span class="dim">{{ item.actorType }} · {{ item.actorName || item.actorUserId || '—' }}</span>
                  @if (item.resourceName) {
                    <span class="dim">·</span>
                    <span class="audit-item__target">{{ item.resourceName }}</span>
                  }
                </div>

                @if (item.reason) {
                  <p class="audit-item__reason">{{ item.reason }}</p>
                }
              </li>
            }
          </ul>

          @if (totalPages() > 1) {
            <div class="pagination">
              <div class="pagination__info">
                Trang <strong>{{ page() }}</strong> / {{ totalPages() }}
              </div>
              <div class="pagination__actions">
                <button
                  type="button"
                  class="btn btn--secondary btn--sm"
                  [disabled]="page() <= 1"
                  (click)="onPageChange(page() - 1)">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                       stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                    <path d="M15 18l-6-6 6-6" />
                  </svg>
                  <span>Trước</span>
                </button>
                <button
                  type="button"
                  class="btn btn--secondary btn--sm"
                  [disabled]="page() >= totalPages()"
                  (click)="onPageChange(page() + 1)">
                  <span>Sau</span>
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                       stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                    <path d="M9 18l6-6-6-6" />
                  </svg>
                </button>
              </div>
            </div>
          }
        }
      </div>
    </section>
  `,
  styles: [`
    :host {
      --ink:           #15243b;
      --ink-strong:    #14284b;
      --ink-dark:      #1b355d;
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
    .state-card--error p { color: var(--danger); }
    .empty-icon { width: 28px; height: 28px; color: var(--muted); opacity: 0.5; }

    .spinner {
      border: 2px solid var(--line-soft);
      border-top-color: var(--ink-strong);
      border-radius: 50%;
      animation: spin 0.8s linear infinite;
    }
    .spinner--sm { width: 18px; height: 18px; }
    @keyframes spin { to { transform: rotate(360deg); } }

    /* Audit list */
    .audit-list {
      list-style: none;
      margin: 0;
      padding: 0;
      display: flex;
      flex-direction: column;
      gap: 10px;
    }

    .audit-item {
      display: flex;
      flex-direction: column;
      gap: 4px;
      padding: 12px 16px;
      background: var(--surface-soft);
      border: 1px solid var(--line-soft);
      border-radius: 7px;
    }

    .audit-item__head {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 8px;
    }

    .audit-item__action {
      font-family: var(--font-sans);
      font-size: 12px;
      font-weight: 500;
      color: var(--accent-ink);
      font-variant-numeric: tabular-nums;
    }

    .audit-item__meta {
      display: flex;
      gap: 6px;
      font-size: 11px;
      color: var(--muted);
      flex-wrap: wrap;
    }

    .audit-item__target {
      color: var(--ink);
      font-weight: 500;
    }

    .audit-item__reason {
      margin: 6px 0 0;
      padding: 6px 10px;
      background: var(--surface);
      border-left: 2px solid var(--line);
      border-radius: 4px;
      font-size: 11px;
      color: var(--ink);
      font-style: italic;
      line-height: 1.7;
    }

    .time-cell {
      font-size: 11px;
      color: var(--muted);
      font-variant-numeric: tabular-nums;
      white-space: nowrap;
    }

    .dim { font-size: 11px; color: var(--muted); }

    /* Pagination */
    .pagination {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 12px;
      margin-top: 20px;
      padding-top: 16px;
      border-top: 1px solid var(--line-soft);
      flex-wrap: wrap;
    }

    .pagination__info {
      font-size: 12px;
      color: var(--muted);
    }
    .pagination__info strong {
      color: var(--ink);
      font-weight: 500;
      font-variant-numeric: tabular-nums;
    }

    .pagination__actions {
      display: flex;
      gap: 8px;
    }

    /* Buttons */
    .btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 6px;
      min-height: 32px;
      padding: 6px 14px;
      border: 1px solid transparent;
      border-radius: 7px;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      line-height: 1.7;
      white-space: nowrap;
      cursor: pointer;
      transition: all 150ms var(--easing);
    }
    .btn svg { width: 12px; height: 12px; flex-shrink: 0; }
    .btn:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; }
    .btn:disabled { opacity: 0.5; cursor: not-allowed; }

    .btn--secondary {
      background: var(--surface);
      color: var(--ink);
      border-color: var(--line);
    }
    .btn--secondary:hover:not(:disabled) {
      background: var(--surface-soft);
      border-color: #a8b4c4;
    }
  `],
})
export class ServiceAuditLogPanelComponent implements OnDestroy {
  private readonly auditLogs = inject(AuditLogService);
  private readonly destroy$ = new Subject<void>();

  readonly serviceId = input.required<string>();

  protected readonly items = signal<AuditLogResponse[]>([]);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly page = signal(1);
  protected readonly pageSize = signal(20);
  protected readonly totalItems = signal(0);

  protected readonly totalPages = computed(() =>
    Math.max(1, Math.ceil(this.totalItems() / this.pageSize())),
  );

  constructor() {
    effect(() => {
      const id = this.serviceId();
      if (id) this.load();
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  load(): void {
    const id = this.serviceId();
    if (!id) return;

    this.loading.set(true);
    this.error.set(null);

    this.auditLogs
      .list({
        page: this.page(),
        pageSize: this.pageSize(),
        resourceType: 'service',
        resourceId: id,
      })
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => this.loading.set(false)),
      )
      .subscribe({
        next: (res) => {
          this.items.set(res.data ?? []);
          this.totalItems.set(res.pagination?.totalItems ?? 0);
        },
        error: (err) => {
          this.error.set(err?.message || 'Không tải được audit log');
        },
      });
  }

  protected onPageChange(page: number): void {
    if (page < 1 || page > this.totalPages()) return;
    this.page.set(page);
    this.load();
  }
}