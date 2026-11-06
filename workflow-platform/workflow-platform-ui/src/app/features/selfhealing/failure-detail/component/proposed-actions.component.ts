import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { ActionTypeLabelPipe } from '../../share/action-type-label.pipe';
import type { FailureStatus, ProposedAction } from '../../models';

const RISK_EMOJI: Record<string, string> = { LOW: '🟢', MEDIUM: '🟡', HIGH: '🔴' };

@Component({
  selector: 'app-proposed-actions',
  standalone: true,
  imports: [TranslatePipe, ActionTypeLabelPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <h2 class="panel__title">{{ 'selfhealing.detail.proposedActions.title' | translate }}</h2>
        <span class="count-badge">{{ actions().length }}</span>
      </header>
      <div class="panel__body">
        @if (actions().length === 0) {
          <p class="empty-note">{{ 'selfhealing.detail.proposedActions.empty' | translate }}</p>
        } @else {
          @if (!canApprove()) {
            <div class="warning-banner">
              ⚠️ Sự cố này đang ở trạng thái
              <strong>{{ failureStatus() }}</strong>
              . Các hành động dưới đây đã được đề xuất nhưng không thể thao tác thêm.
            </div>
          }

          @for (action of actions(); track action.id) {
            <article class="action-card" [class]="'action-card--risk-' + action.riskLevel.toLowerCase()">
              <header class="action-card__head">
                <div class="action-card__title-block">
                  <h3 class="action-card__title">{{ action.actionType | actionTypeLabel | translate }}</h3>
                  <div class="action-card__badges">
                    <span class="risk-badge" [class]="'risk-badge--' + action.riskLevel.toLowerCase()">
                      {{ riskEmoji(action.riskLevel) }}
                      {{ 'selfhealing.risk.' + action.riskLevel.toLowerCase() | translate }}
                    </span>
                  </div>
                </div>
              </header>

              @if (action.rationale) {
                <div class="action-card__rationale">
                  <span class="rationale__label">💡 Lý do:</span>
                  <span class="rationale__text">{{ action.rationale }}</span>
                </div>
              }

              <footer class="action-card__actions">
                <button
                  type="button"
                  class="btn btn--secondary btn--sm"
                  [disabled]="!canApprove()"
                  (click)="dryRun.emit(action.id)">
                  👁 Xem trước
                </button>
                <button
                  type="button"
                  class="btn btn--danger btn--sm"
                  [disabled]="!canApprove()"
                  (click)="reject.emit(action.id)">
                  Từ chối
                </button>
                <button
                  type="button"
                  class="btn btn--primary btn--sm"
                  [disabled]="!canApprove()"
                  (click)="approve.emit(action.id)">
                  ✓ Duyệt
                </button>
              </footer>
            </article>
          }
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
        box-shadow: var(--shadow-sm);
        overflow: hidden;
      }
      .panel__header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        padding: var(--space-5) var(--space-7);
        border-bottom: 1px solid var(--color-gray-100);
      }
      .panel__title {
        margin: 0;
        font-size: var(--text-lg);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .count-badge {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        min-width: 24px;
        height: 20px;
        padding: 0 8px;
        border-radius: var(--radius-pill);
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        font-family: var(--font-mono);
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
      }
      .panel__body {
        padding: var(--space-6) var(--space-7);
        display: flex;
        flex-direction: column;
        gap: var(--space-4);
      }
      .empty-note {
        margin: 0;
        padding: var(--space-5);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        color: var(--color-gray-500);
        font-size: var(--text-sm);
        text-align: center;
      }
      .action-card {
        padding: var(--space-5);
        border: 1px solid var(--color-gray-200);
        border-radius: var(--radius-lg);
        display: flex;
        flex-direction: column;
        gap: var(--space-4);
        background: #fff;
      }
      .action-card--risk-high {
        border-color: var(--color-danger-border);
      }
      .action-card--risk-medium {
        border-color: var(--color-warning-border);
      }
      .action-card__title {
        margin: 0 0 var(--space-2);
        font-size: var(--text-md);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .action-card__badges {
        display: flex;
        flex-wrap: wrap;
        gap: 6px;
      }
      .risk-badge {
        display: inline-flex;
        align-items: center;
        gap: 4px;
        padding: 3px 10px;
        border-radius: var(--radius-pill);
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
      }
      .risk-badge--low {
        background: var(--color-success-soft);
        color: var(--color-success);
      }
      .risk-badge--medium {
        background: var(--color-warning-soft);
        color: var(--color-warning);
      }
      .risk-badge--high {
        background: var(--color-danger-soft);
        color: var(--color-danger);
      }
      .auto-badge {
        display: inline-flex;
        align-items: center;
        padding: 3px 10px;
        border-radius: var(--radius-pill);
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
      }
      .action-card__rationale {
        display: flex;
        gap: var(--space-2);
        padding: var(--space-3) var(--space-4);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        font-size: var(--text-sm);
        line-height: var(--leading-normal);
      }
      .rationale__label {
        font-weight: var(--weight-semibold);
        color: var(--color-gray-700);
        white-space: nowrap;
      }
      .rationale__text {
        color: var(--color-gray-600);
      }
      .params {
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
        padding: var(--space-3) var(--space-4);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
      }
      .params__label {
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }
      .params__list {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: 4px;
      }
      .params__row {
        display: flex;
        justify-content: space-between;
        gap: var(--space-3);
        font-size: var(--text-sm);
      }
      .params__key {
        color: var(--color-gray-600);
        font-weight: var(--weight-medium);
      }
      .params__value {
        font-family: var(--font-mono);
        color: var(--color-gray-900);
        background: #fff;
        padding: 1px 8px;
        border-radius: var(--radius-xs);
        font-size: var(--text-xs);
      }
      .action-card__actions {
        display: flex;
        justify-content: flex-end;
        gap: var(--space-3);
        flex-wrap: wrap;
        padding-top: var(--space-3);
        border-top: 1px solid var(--color-gray-100);
      }
      .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        height: 32px;
        padding: 0 var(--space-5);
        border: 1px solid transparent;
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-sm);
        font-weight: var(--weight-semibold);
        white-space: nowrap;
        cursor: pointer;
      }
      .btn--primary {
        background: var(--color-primary);
        color: #fff;
      }
      .btn--primary:hover {
        background: var(--color-primary-dark);
      }
      .btn--secondary {
        background: #fff;
        color: var(--color-gray-700);
        border-color: var(--color-gray-300);
      }
      .btn--secondary:hover {
        background: var(--color-gray-50);
      }
      .btn--danger {
        background: #fff;
        color: var(--color-danger);
        border-color: var(--color-danger-border);
      }
      .btn--danger:hover {
        background: var(--color-danger-soft);
      }
      .warning-banner {
        padding: var(--space-3) var(--space-4);
        background: var(--color-warning-soft);
        border: 1px solid var(--color-warning-border);
        border-radius: var(--radius-md);
        color: var(--color-warning);
        font-size: var(--text-sm);
        margin-bottom: var(--space-3);
      }
      .btn:disabled {
        opacity: 0.5;
        cursor: not-allowed;
      }
    `,
  ],
})
export class ProposedActionsComponent {
  readonly actions = input<readonly ProposedAction[]>([]);
  readonly failureStatus = input.required<FailureStatus>();
  readonly approve = output<string>();
  readonly reject = output<string>();
  readonly dryRun = output<string>();

  protected readonly canApprove = computed(() => this.failureStatus() === 'AWAITING_APPROVAL');
  protected riskEmoji(riskLevel: string): string {
    return RISK_EMOJI[riskLevel] ?? '⚪';
  }
}
