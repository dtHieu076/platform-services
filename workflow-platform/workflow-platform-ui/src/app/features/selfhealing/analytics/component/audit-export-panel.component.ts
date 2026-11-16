import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AgentSessionService } from '../../services/agent-session.service';
import type { AuditExportRow } from '../../models';

@Component({
  selector: 'app-audit-export-panel',
  standalone: true,
  imports: [FormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <h2 class="panel__title">Audit Export</h2>
        <p class="panel__subtitle">
          Xuất audit trail của agent — mọi action đã thực hiện, chính sách đã áp dụng, người phê duyệt. Dùng cho
          compliance review hoặc điều tra sự cố.
        </p>
      </header>

      <div class="panel__body">
        <div class="toolbar">
          <label class="field">
            <span class="field__label">Từ</span>
            <input type="datetime-local" class="field__input" [ngModel]="from()" (ngModelChange)="from.set($event)" />
          </label>
          <label class="field">
            <span class="field__label">Đến</span>
            <input type="datetime-local" class="field__input" [ngModel]="to()" (ngModelChange)="to.set($event)" />
          </label>
          <button type="button" class="btn btn--primary" [disabled]="loading()" (click)="onLoad()">
            {{ loading() ? 'Đang tải...' : 'Tải dữ liệu' }}
          </button>
          <button type="button" class="btn btn--secondary" [disabled]="rows().length === 0" (click)="onExportCsv()">
            Export CSV
          </button>
        </div>

        @if (error()) {
          <div class="error-banner">{{ error() }}</div>
        }

        @if (rows().length === 0 && !loading()) {
          <p class="empty">Chưa có dữ liệu. Chọn khoảng thời gian và bấm "Tải dữ liệu".</p>
        } @else if (rows().length > 0) {
          <p class="count">{{ rows().length }} dòng</p>
          <div class="table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>Thời gian</th>
                  <th>Failure</th>
                  <th>Action</th>
                  <th>Policy</th>
                  <th>Người duyệt</th>
                  <th>Kết quả</th>
                  <th>Outcome</th>
                </tr>
              </thead>
              <tbody>
                @for (r of rows(); track r.sessionId + r.actionType + r.occurredAt) {
                  <tr>
                    <td class="mono">{{ formatTime(r.occurredAt) }}</td>
                    <td>
                      <code>{{ shortId(r.failureId) }}</code>
                    </td>
                    <td>{{ r.actionType ?? '—' }}</td>
                    <td>
                      @if (r.policyDecision) {
                        <span class="policy-badge" [attr.data-policy]="r.policyDecision">
                          {{ r.policyDecision }}
                        </span>
                      } @else {
                        —
                      }
                    </td>
                    <td>
                      <code>{{ r.approvedBy ? shortId(r.approvedBy) : '—' }}</code>
                    </td>
                    <td>{{ r.resultStatus ?? '—' }}</td>
                    <td>{{ r.outcome ?? '—' }}</td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      </div>
    </section>
  `,
  styles: [
    `
      .panel {
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-xl);
        overflow: hidden;
      }
      .panel__header {
        padding: var(--space-5) var(--space-7);
        border-bottom: 1px solid var(--color-gray-100);
      }
      .panel__title {
        margin: 0 0 4px;
        font-size: var(--text-lg);
        font-weight: var(--weight-bold);
      }
      .panel__subtitle {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-500);
      }
      .panel__body {
        padding: var(--space-6) var(--space-7);
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
      }
      .toolbar {
        display: flex;
        gap: var(--space-3);
        align-items: flex-end;
        flex-wrap: wrap;
      }
      .field {
        display: flex;
        flex-direction: column;
        gap: 4px;
      }
      .field__label {
        font-size: var(--text-sm);
        font-weight: var(--weight-semibold);
        color: var(--color-gray-700);
      }
      .field__input {
        height: 36px;
        padding: 0 12px;
        border: 1px solid var(--color-gray-300);
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-sm);
      }
      .btn {
        display: inline-flex;
        align-items: center;
        padding: 0 20px;
        height: 36px;
        border-radius: var(--radius-md);
        border: 1px solid transparent;
        font: inherit;
        font-size: var(--text-base);
        font-weight: var(--weight-semibold);
        cursor: pointer;
      }
      .btn--primary {
        background: var(--color-primary);
        color: #fff;
      }
      .btn--secondary {
        background: #fff;
        color: var(--color-gray-700);
        border-color: var(--color-gray-300);
      }
      .btn:disabled {
        opacity: 0.5;
        cursor: not-allowed;
      }
      .count {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-500);
      }
      .empty {
        text-align: center;
        padding: 40px;
        color: var(--color-gray-500);
        font-size: var(--text-sm);
      }
      .table-wrap {
        overflow-x: auto;
        border: 1px solid var(--color-gray-200);
        border-radius: var(--radius-md);
      }
      .data-table {
        width: 100%;
        border-collapse: collapse;
        font-size: var(--text-sm);
      }
      .data-table th {
        text-align: left;
        padding: 10px 14px;
        background: var(--color-gray-50);
        color: var(--color-gray-600);
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        border-bottom: 1px solid var(--color-gray-200);
      }
      .data-table td {
        padding: 10px 14px;
        border-bottom: 1px solid var(--color-gray-100);
      }
      .mono {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
      }
      code {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        background: var(--color-gray-100);
        padding: 1px 6px;
        border-radius: var(--radius-xs);
      }
      .policy-badge {
        padding: 1px 8px;
        border-radius: var(--radius-xs);
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
      }
      .policy-badge[data-policy='AUTO'] {
        background: #dcfce7;
        color: #15803d;
      }
      .policy-badge[data-policy='NEED_APPROVAL'] {
        background: #fef3c7;
        color: #b45309;
      }
      .policy-badge[data-policy='DENY'] {
        background: #fee2e2;
        color: #b91c1c;
      }
      .error-banner {
        padding: var(--space-3) var(--space-4);
        background: var(--color-danger-soft);
        border: 1px solid var(--color-danger-border);
        border-radius: var(--radius-md);
        color: var(--color-danger);
      }
    `,
  ],
})
export class AuditExportPanelComponent implements OnInit {
  private readonly api = inject(AgentSessionService);

  protected readonly loading = signal(false);
  protected readonly rows = signal<readonly AuditExportRow[]>([]);
  protected readonly error = signal<string | null>(null);
  protected readonly from = signal(this.defaultFrom());
  protected readonly to = signal(this.defaultTo());

  ngOnInit(): void {
    this.onLoad();
  }

  protected onLoad(): void {
    this.loading.set(true);
    this.error.set(null);
    const params = {
      from: this.from() ? new Date(this.from()).toISOString() : undefined,
      to: this.to() ? new Date(this.to()).toISOString() : undefined,
    };
    this.api.auditExport(params).subscribe({
      next: (res) => {
        this.rows.set(res.data ?? []);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(err?.message ?? 'Không tải được audit data');
        this.loading.set(false);
      },
    });
  }

  protected onExportCsv(): void {
    const data = this.rows();
    if (data.length === 0) return;
    const header = [
      'occurredAt',
      'sessionId',
      'failureId',
      'actionType',
      'policyDecision',
      'approvedBy',
      'approvedAt',
      'resultStatus',
      'outcome',
    ];
    const lines = [header.join(',')];
    for (const r of data) {
      lines.push(
        [
          r.occurredAt ?? '',
          r.sessionId,
          r.failureId,
          r.actionType ?? '',
          r.policyDecision ?? '',
          r.approvedBy ?? '',
          r.approvedAt ?? '',
          r.resultStatus ?? '',
          r.outcome ?? '',
        ]
          .map((v) => `"${String(v).replace(/"/g, '""')}"`)
          .join(','),
      );
    }
    const blob = new Blob([lines.join('\n')], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `agent-audit-${Date.now()}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  }

  protected shortId(v: string | null): string {
    if (!v) return '—';
    return v.length > 10 ? v.slice(0, 8) + '…' : v;
  }

  protected formatTime(v: string | null): string {
    if (!v) return '—';
    return new Date(v).toLocaleString('vi-VN');
  }

  private defaultFrom(): string {
    const d = new Date(Date.now() - 30 * 24 * 3600 * 1000);
    return d.toISOString().slice(0, 16);
  }
  private defaultTo(): string {
    return new Date().toISOString().slice(0, 16);
  }
}
