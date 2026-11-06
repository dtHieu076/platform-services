import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { ServiceCredentialListItemResponse } from '../../../models';

@Component({
  selector: 'app-service-credentials-modal',
  standalone: true,
  imports: [CommonModule, DateRelativePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="modal-overlay" (click)="close.emit()">
      <section class="modal" role="dialog" aria-modal="true" (click)="$event.stopPropagation()">
        <header class="modal__header">
          <div>
            <h2 class="modal__title">API Credentials</h2>
            <p class="modal__subtitle">Danh sách API Key của service này.</p>
          </div>
          <button type="button" class="modal__close" (click)="close.emit()" aria-label="Đóng">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </header>

        <div class="modal__form">
          @if (credentials().length === 0) {
            <div class="state-card state-card--empty">
              <div class="empty-illustration" aria-hidden="true">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"
                     stroke-linecap="round" stroke-linejoin="round">
                  <circle cx="7.5" cy="15.5" r="5.5" />
                  <path d="M11 11l8-8" />
                  <path d="M15 7l3 3" />
                  <path d="M18 4l2 2" />
                </svg>
              </div>
              <h3>Chưa có API key nào</h3>
              <p>Bấm bên dưới để cấp API Key đầu tiên cho service này.</p>
              <button type="button" class="btn btn--primary" (click)="issueCredential.emit()">
                Cấp API Key đầu tiên
              </button>
            </div>
          } @else {
            <div class="table-card">
              <div class="table-wrapper">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>Prefix</th>
                      <th>Label</th>
                      <th>Issued</th>
                      <th>Expires</th>
                      <th>Trạng thái</th>
                      <th class="text-right">Thao tác</th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (cred of credentials(); track cred.id) {
                      <tr [class.row--revoked]="!!cred.revokedAt">
                        <td>
                          <span class="code-inline">{{ cred.apiKeyPrefix }}</span>
                        </td>
                        <td class="cell-text">{{ cred.label || '—' }}</td>
                        <td><span class="time-cell">{{ cred.issuedAt | dateRelative }}</span></td>
                        <td>
                          @if (cred.expiresAt) {
                            <span class="time-cell">{{ cred.expiresAt | dateRelative }}</span>
                          } @else {
                            <span class="dim">Không hết hạn</span>
                          }
                        </td>
                        <td>
                          @if (cred.revokedAt) {
                            <span class="status-pill status-pill--deleted">
                              <span class="status-pill__dot" aria-hidden="true"></span>
                              Đã thu hồi
                            </span>
                          } @else {
                            <span class="status-pill status-pill--active">
                              <span class="status-pill__dot" aria-hidden="true"></span>
                              Hoạt động
                            </span>
                          }
                        </td>
                        <td class="text-right">
                          @if (!cred.revokedAt) {
                            <button
                              type="button"
                              class="link-action link-action--danger"
                              [disabled]="revoking()"
                              (click)="revoke.emit(cred.id)">
                              Thu hồi
                            </button>
                          }
                        </td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }
        </div>

        <footer class="modal__footer">
          <button type="button" class="btn btn--secondary" (click)="close.emit()">Đóng</button>
          <button type="button" class="btn btn--primary" (click)="issueCredential.emit()">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M12 5v14M5 12h14" />
            </svg>
            <span>Cấp API Key mới</span>
          </button>
        </footer>
      </section>
    </div>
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
      --surface-hover: #f3f5f8;
      --success:       #047857;
      --danger:        #b91c1c;
      --danger-soft:   #fee2e2;
      --danger-border: #f0caca;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      --font-display: 'Playfair Display', 'Lora', Georgia, serif;
      --easing:       cubic-bezier(0.16, 1, 0.3, 1);
      display: block;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .modal-overlay {
      position: fixed;
      inset: 0;
      z-index: 1000;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 20px;
      background: rgba(21, 36, 59, 0.4);
      backdrop-filter: blur(2px);
    }

    .modal {
      width: min(100%, 760px);
      max-height: calc(100dvh - 40px);
      display: flex;
      flex-direction: column;
      overflow: hidden;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 16px;
      box-shadow: 0 24px 60px rgba(21, 36, 59, 0.15);
      font-family: var(--font-sans);
      font-size: 13px;
      color: var(--ink);
    }

    .modal__header {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      gap: 16px;
      padding: 24px 28px;
      border-bottom: 1px solid var(--line-soft);
      flex-shrink: 0;
    }

    .modal__title {
      margin: 0;
      font-family: var(--font-display);
      font-size: 22px;
      font-weight: 500;
      line-height: 1.3;
      letter-spacing: 0;
      color: var(--ink);
    }

    .modal__subtitle {
      margin: 6px 0 0;
      font-size: 12px;
      line-height: 1.7;
      color: var(--muted);
    }

    .modal__close {
      display: grid;
      place-items: center;
      width: 30px;
      height: 30px;
      padding: 0;
      flex-shrink: 0;
      border: 0;
      border-radius: 7px;
      background: transparent;
      color: var(--muted);
      cursor: pointer;
      transition: background 150ms var(--easing), color 150ms var(--easing);
    }
    .modal__close svg { width: 16px; height: 16px; }
    .modal__close:hover { background: var(--surface-soft); color: var(--ink); }
    .modal__close:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; }

    .modal__form {
      display: flex;
      flex-direction: column;
      gap: 18px;
      padding: 24px 28px;
      overflow-y: auto;
      flex: 1 1 auto;
      min-height: 0;
    }

    .modal__footer {
      display: flex;
      justify-content: flex-end;
      gap: 10px;
      padding: 20px 28px 24px;
      border-top: 1px solid var(--line-soft);
      flex-shrink: 0;
    }

    /* ============================================================
       Empty state
       ============================================================ */
    .state-card {
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 12px;
    }
    .state-card--empty {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 14px;
      padding: 60px 24px;
      text-align: center;
    }
    .state-card--empty h3 {
      margin: 0;
      font-family: var(--font-sans);
      font-size: 15px;
      font-weight: 500;
      color: var(--ink);
    }
    .state-card--empty p {
      margin: 0 0 12px;
      font-size: 13px;
      color: var(--muted);
      max-width: 380px;
      line-height: 1.7;
    }

    .empty-illustration {
      display: grid;
      place-items: center;
      width: 56px;
      height: 56px;
      border-radius: 12px;
      background: var(--surface-soft);
      color: var(--muted);
    }
    .empty-illustration svg { width: 26px; height: 26px; }

    /* ============================================================
       Table
       ============================================================ */
    .table-card {
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 12px;
      overflow: hidden;
    }

    .table-wrapper { overflow-x: auto; }

    .data-table {
      width: 100%;
      min-width: 680px;
      border-collapse: collapse;
      font-size: 12px;
    }

    .data-table th {
      padding: 12px 16px;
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
      padding: 12px 16px;
      border-bottom: 1px solid var(--line-soft);
      color: var(--ink);
      vertical-align: middle;
    }

    .data-table td.text-right { text-align: right; }

    .data-table tbody tr:last-child td { border-bottom: none; }
    .data-table tbody tr:hover { background: var(--surface-soft); }
    .data-table tbody tr.row--revoked td { opacity: 0.55; }

    /* ============================================================
       Cells
       ============================================================ */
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

    .cell-text {
      color: var(--ink);
      font-size: 12px;
    }

    .time-cell {
      font-size: 11px;
      color: var(--muted);
      font-variant-numeric: tabular-nums;
      white-space: nowrap;
    }

    .dim {
      color: var(--muted);
      font-size: 11px;
      font-style: italic;
    }

    /* ============================================================
       Status pill — dot + text, no bg
       ============================================================ */
    .status-pill {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 0;
      background: transparent;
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

    .status-pill--active  { color: var(--success); }
    .status-pill--deleted { color: var(--danger); }

    /* ============================================================
       Link action
       ============================================================ */
    .link-action {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      padding: 4px 0;
      background: transparent;
      border: 0;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      color: var(--accent-ink);
      text-decoration: none;
      cursor: pointer;
      transition: color 150ms var(--easing);
    }
    .link-action--danger { color: var(--danger); }
    .link-action:hover:not(:disabled) { text-decoration: underline; text-underline-offset: 4px; }
    .link-action:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; border-radius: 4px; }
    .link-action:disabled { opacity: 0.5; cursor: not-allowed; }

    /* ============================================================
       Buttons
       ============================================================ */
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

    @media (max-width: 640px) {
      .modal-overlay { padding: 0; align-items: flex-end; }
      .modal {
        width: 100%;
        max-height: 92dvh;
        border-radius: 16px 16px 0 0;
      }
      .modal__header, .modal__form { padding: 20px; }
      .modal__footer { padding: 16px 20px 20px; }
      .modal__footer .btn { flex: 1; justify-content: center; }
    }

    @media (prefers-reduced-motion: reduce) {
      *, *::before, *::after {
        transition-duration: 0.01ms !important;
        animation-duration: 0.01ms !important;
      }
    }
  `],
})
export class ServiceCredentialsModalComponent {
  readonly credentials = input.required<ServiceCredentialListItemResponse[]>();
  readonly revoking = input<boolean>(false);

  readonly close = output<void>();
  readonly issueCredential = output<void>();
  readonly revoke = output<string>();
}