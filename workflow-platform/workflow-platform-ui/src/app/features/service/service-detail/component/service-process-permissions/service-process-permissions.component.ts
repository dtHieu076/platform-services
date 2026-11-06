import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { ServiceProcessPermissionResponse } from '../../../models';

@Component({
  selector: 'app-service-process-permissions',
  standalone: true,
  imports: [CommonModule, RouterLink, DateRelativePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel" aria-label="Quyền khởi tạo process">
      <header class="panel__header">
        <div class="panel__title-group">
          <h3 class="panel__title">Quyền khởi tạo Process</h3>
          <p class="panel__hint">
            Service này được phép start các process definition dưới đây. Quyền được cấp/thu hồi bởi Platform Admin.
          </p>
        </div>
        <div class="panel__actions">
          <span class="count-badge">{{ permissions().length }} quyền</span>
          <button type="button" class="btn btn--primary btn--sm" [disabled]="loading()" (click)="onGrantClick()">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M12 5v14M5 12h14" />
            </svg>
            <span>Cấp quyền Process</span>
          </button>
        </div>
      </header>

      <div class="panel__body panel__body--flush">
        @if (loading()) {
          <div class="state-card state-card--loading">
            <div class="spinner spinner--sm"></div>
            <p>Đang tải...</p>
          </div>
        } @else if (isEmpty()) {
          <div class="state-card state-card--empty">
            <svg class="empty-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                 stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M9 12l2 2 4-4M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" />
            </svg>
            <h3>Chưa có quyền nào</h3>
            <p>Service chưa có quyền khởi tạo process nào.</p>
            <button type="button" class="btn btn--secondary btn--sm" (click)="onGrantClick()">
              Cấp quyền Process đầu tiên
            </button>
          </div>
        } @else {
          <table class="data-table">
            <thead>
              <tr>
                <th>Process</th>
                <th>Cấp lúc</th>
                <th>Cấp bởi</th>
                <th class="text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody>
              @for (p of permissions(); track p.id) {
                <tr>
                  <td>
                    <div class="process-cell">
                      <div class="process-cell__main">
                        <span class="process-cell__name">
                          {{ p.processDefinitionName || '(không xác định)' }}
                        </span>
                        @if (p.processDefinitionVersion !== null) {
                          <span class="version-chip">v{{ p.processDefinitionVersion }}</span>
                        }
                        @if (p.processDefinitionStatus; as st) {
                          <span class="status-pill" [class]="'status-pill--' + st">
                            {{ st }}
                          </span>
                        }
                      </div>
                      @if (p.processDefinitionKey; as key) {
                        <span class="code-inline">{{ key }}</span>
                      }
                    </div>
                  </td>
                  <td>
                    <span class="time-cell">{{ p.grantedAt | dateRelative }}</span>
                  </td>
                  <td>
                    <span class="dim">{{ p.grantedByName || p.grantedBy || '—' }}</span>
                  </td>
                  <td class="text-right">
                    <a class="link-action" [routerLink]="['/process-definitions', p.processDefinitionId]">
                      Xem definition
                      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                           stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                        <path d="M9 18l6-6-6-6" />
                      </svg>
                    </a>
                  </td>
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
      --ink-dark:      #1b355d;
      --muted:         #637083;
      --accent-ink:    #b6430e;
      --line:          #dce2e9;
      --line-soft:     #e9edf2;
      --surface:       #ffffff;
      --surface-soft:  #f8fafc;
      --success:       #047857;
      --warning:       #92400e;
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
      max-width: 640px;
    }

    .panel__actions {
      display: flex;
      align-items: center;
      gap: 12px;
      flex-shrink: 0;
    }

    .panel__body { padding: 20px 24px; }
    .panel__body--flush { padding: 0; }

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
      padding: 60px 20px;
      text-align: center;
    }
    .state-card p { margin: 0; font-size: 13px; color: var(--muted); line-height: 1.7; }
    .state-card h3 { margin: 0; font-size: 15px; font-weight: 500; color: var(--ink); }
    .empty-icon { width: 28px; height: 28px; color: var(--muted); opacity: 0.5; }

    .spinner {
      border: 2px solid var(--line-soft);
      border-top-color: var(--ink-strong);
      border-radius: 50%;
      animation: spin 0.8s linear infinite;
    }
    .spinner--sm { width: 18px; height: 18px; }
    @keyframes spin { to { transform: rotate(360deg); } }

    /* Table */
    .data-table {
      width: 100%;
      min-width: 720px;
      border-collapse: collapse;
      font-size: 12px;
    }

    .data-table th {
      padding: 14px 24px;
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
      padding: 14px 24px;
      border-bottom: 1px solid var(--line-soft);
      color: var(--ink);
      vertical-align: middle;
    }

    .data-table td.text-right { text-align: right; }

    .data-table tbody tr:last-child td { border-bottom: none; }
    .data-table tbody tr:hover { background: var(--surface-soft); }

    /* Cells */
    .process-cell { display: flex; flex-direction: column; gap: 4px; }
    .process-cell__main { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
    .process-cell__name { font-size: 12px; font-weight: 500; color: var(--ink); }

    .code-inline {
      display: inline-block;
      padding: 0 6px;
      background: var(--surface-soft);
      border: 1px solid var(--line-soft);
      border-radius: 4px;
      font-size: 10px;
      font-weight: 500;
      color: var(--muted);
      font-variant-numeric: tabular-nums;
      line-height: 1.5;
      align-self: flex-start;
    }

    .version-chip {
      display: inline-flex;
      align-items: center;
      height: 18px;
      padding: 0 6px;
      background: var(--surface-soft);
      border: 1px solid var(--line-soft);
      border-radius: 4px;
      font-size: 10px;
      font-weight: 500;
      color: var(--muted);
      font-variant-numeric: tabular-nums;
    }

    .time-cell {
      font-size: 11px;
      color: var(--muted);
      font-variant-numeric: tabular-nums;
      white-space: nowrap;
    }

    .dim { font-size: 12px; color: var(--muted); }

    /* Status pill — dot + text, no bg */
    .status-pill {
      display: inline-flex;
      align-items: center;
      gap: 5px;
      padding: 0;
      background: transparent;
      font-size: 11px;
      font-weight: 500;
      white-space: nowrap;
    }

    .status-pill::before {
      content: '';
      display: inline-block;
      width: 5px;
      height: 5px;
      border-radius: 50%;
      background: currentColor;
      flex-shrink: 0;
    }

    .status-pill--active { color: var(--success); }
    .status-pill--suspended { color: var(--warning); }
    .status-pill--archived { color: var(--muted); }

    /* Link action */
    .link-action {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      padding: 0;
      background: transparent;
      border: 0;
      font-size: 12px;
      font-weight: 500;
      color: var(--accent-ink);
      text-decoration: none;
      cursor: pointer;
    }
    .link-action svg { width: 12px; height: 12px; }
    .link-action:hover { text-decoration: underline; text-underline-offset: 4px; }
    .link-action:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; border-radius: 4px; }

    /* Buttons */
    .btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 6px;
      min-height: 40px;
      padding: 10px 20px;
      border: 1px solid transparent;
      border-radius: 7px;
      font-family: var(--font-sans);
      font-size: 12px;
      font-weight: 500;
      line-height: 1.7;
      white-space: nowrap;
      cursor: pointer;
      transition: all 150ms var(--easing);
    }

    .btn svg { width: 14px; height: 14px; flex-shrink: 0; }
    .btn:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; }
    .btn:disabled { opacity: 0.5; cursor: not-allowed; }

    .btn--primary {
      background: var(--ink-strong);
      color: #ffffff;
    }
    .btn--primary:hover:not(:disabled) { background: var(--ink-dark); }

    .btn--secondary {
      background: var(--surface);
      color: var(--ink);
      border-color: var(--line);
    }
    .btn--secondary:hover:not(:disabled) {
      background: var(--surface-soft);
      border-color: #a8b4c4;
    }

    .btn--sm {
      min-height: 32px;
      padding: 6px 14px;
      font-size: 11px;
    }
    .btn--sm svg { width: 12px; height: 12px; }
  `],
})
export class ServiceProcessPermissionsComponent {
  readonly permissions = input.required<ServiceProcessPermissionResponse[]>();
  readonly loading = input<boolean>(false);

  readonly openGrantModal = output<void>();

  protected readonly isEmpty = computed(() => this.permissions().length === 0);

  protected onGrantClick(): void {
    this.openGrantModal.emit();
  }
}