import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

import { ActionTypeLabelPipe } from '../../share/action-type-label.pipe';
import type { ProposedAction } from '../../models';

@Component({
  selector: 'app-approve-remediation-modal',
  standalone: true,
  imports: [FormsModule, TranslatePipe, ActionTypeLabelPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="modal-overlay" (click)="onClose()">
      <div class="modal" (click)="$event.stopPropagation()">
        <header class="modal__header">
          <div>
            <h2 class="modal__title">{{ 'selfhealing.approval.approveTitle' | translate }}</h2>
            <p class="modal__subtitle">{{ 'selfhealing.approval.approveSubtitle' | translate }}</p>
          </div>
          <button type="button" class="modal__close" (click)="onClose()" aria-label="Đóng">×</button>
        </header>

        <div class="modal__body">
          @if (errorMessage()) {
            <div class="error-banner">{{ errorMessage() }}</div>
          }

          @if (action(); as a) {
            <dl class="info">
              <div class="info__row">
                <dt>{{ 'selfhealing.approval.actionType' | translate }}</dt>
                <dd>
                  <strong>{{ a.actionType | actionTypeLabel | translate }}</strong>
                </dd>
              </div>
              <div class="info__row">
                <dt>{{ 'selfhealing.approval.risk' | translate }}</dt>
                <dd>
                  <span class="risk-badge" [class]="'risk-badge--' + a.riskLevel.toLowerCase()">
                    {{ 'selfhealing.risk.' + a.riskLevel.toLowerCase() | translate }}
                  </span>
                </dd>
              </div>
            </dl>

            @if (hasParams()) {
              <div class="params">
                <h3 class="params__label">{{ 'selfhealing.approval.params' | translate }}</h3>
                <dl>
                  @for (kv of params(); track kv.key) {
                    <div class="params__row">
                      <dt>{{ kv.key }}</dt>
                      <dd>
                        <code>{{ kv.value }}</code>
                      </dd>
                    </div>
                  }
                </dl>
              </div>
            }

            @if (a.rationale) {
              <p class="rationale">{{ a.rationale }}</p>
            }
          }

          <label class="ack">
            <input type="checkbox" [ngModel]="acknowledged()" (ngModelChange)="acknowledged.set($event)" />
            <span>{{ 'selfhealing.approval.acknowledge' | translate }}</span>
          </label>
        </div>

        <footer class="modal__footer">
          <button type="button" class="btn btn--secondary" [disabled]="loading()" (click)="onClose()">
            {{ 'common.actions.cancel' | translate }}
          </button>
          <button
            type="button"
            class="btn btn--primary"
            [disabled]="!acknowledged() || loading()"
            (click)="onConfirm()">
            {{ (loading() ? 'common.status.saving' : 'selfhealing.approval.confirmApprove') | translate }}
          </button>
        </footer>
      </div>
    </div>
  `,
  styles: [
    `
      .modal-overlay {
        position: fixed;
        inset: 0;
        z-index: var(--z-modal);
        display: flex;
        align-items: center;
        justify-content: center;
        padding: var(--space-7);
        background: rgba(15, 23, 42, 0.5);
        backdrop-filter: blur(3px);
      }
      .modal {
        width: min(100%, 560px);
        max-height: calc(100dvh - 40px);
        overflow: hidden;
        display: flex;
        flex-direction: column;
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-xl);
        box-shadow: var(--shadow-modal);
      }
      .modal__header {
        display: flex;
        justify-content: space-between;
        align-items: flex-start;
        gap: var(--space-6);
        padding: var(--space-7) var(--space-8);
        border-bottom: 1px solid var(--color-gray-100);
      }
      .modal__title {
        margin: 0 0 4px;
        font-size: var(--text-xl);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .modal__subtitle {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-500);
      }
      .modal__close {
        display: grid;
        place-items: center;
        width: 30px;
        height: 30px;
        padding: 0;
        border: 0;
        border-radius: var(--radius-sm);
        background: transparent;
        color: var(--color-gray-500);
        font-size: 22px;
        cursor: pointer;
      }
      .modal__close:hover {
        background: var(--color-gray-100);
      }
      .modal__body {
        padding: var(--space-7) var(--space-8);
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
        overflow-y: auto;
        flex: 1 1 auto;
        min-height: 0;
      }
      .modal__footer {
        display: flex;
        justify-content: flex-end;
        gap: var(--space-3);
        padding: var(--space-5) var(--space-8);
        border-top: 1px solid var(--color-gray-100);
      }
      .error-banner {
        padding: var(--space-4) var(--space-5);
        background: var(--color-danger-soft);
        border: 1px solid var(--color-danger-border);
        border-radius: var(--radius-md);
        color: var(--color-danger);
        font-size: var(--text-sm);
      }
      .info {
        display: flex;
        flex-direction: column;
        gap: var(--space-3);
        margin: 0;
      }
      .info__row {
        display: flex;
        justify-content: space-between;
        gap: var(--space-4);
      }
      .info__row dt {
        font-size: var(--text-sm);
        color: var(--color-gray-500);
      }
      .info__row dd {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-900);
      }
      .risk-badge {
        padding: 2px 8px;
        border-radius: var(--radius-sm);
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
      .params {
        padding: var(--space-4);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        display: flex;
        flex-direction: column;
        gap: var(--space-3);
      }
      .params__label {
        margin: 0;
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }
      .params dl {
        display: grid;
        grid-template-columns: max-content 1fr;
        gap: 4px 12px;
        margin: 0;
        font-size: var(--text-sm);
      }
      .params__row {
        display: contents;
      }
      .params dt {
        color: var(--color-gray-500);
      }
      .params dd {
        margin: 0;
      }
      .params code {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        color: var(--color-gray-700);
        word-break: break-all;
      }
      .rationale {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-600);
        line-height: var(--leading-relaxed);
      }
      .ack {
        display: flex;
        gap: var(--space-3);
        align-items: flex-start;
        font-size: var(--text-sm);
        color: var(--color-gray-700);
        cursor: pointer;
        padding: var(--space-4);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
      }
      .ack input {
        margin-top: 2px;
        accent-color: var(--color-primary);
        flex-shrink: 0;
      }
      .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        height: 36px;
        padding: 0 var(--space-6);
        border: 1px solid transparent;
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-base);
        font-weight: var(--weight-semibold);
        cursor: pointer;
        transition: all 150ms var(--easing-standard);
      }
      .btn:disabled {
        opacity: 0.5;
        cursor: not-allowed;
      }
      .btn--primary {
        background: var(--color-primary);
        color: #fff;
      }
      .btn--primary:hover:not(:disabled) {
        background: var(--color-primary-dark);
      }
      .btn--secondary {
        background: #fff;
        color: var(--color-gray-700);
        border-color: var(--color-gray-300);
      }
      .btn--secondary:hover:not(:disabled) {
        background: var(--color-gray-50);
      }
      @media (max-width: 600px) {
        .modal-overlay {
          padding: 0;
          align-items: flex-end;
        }
        .modal {
          width: 100%;
          max-height: 92dvh;
          border-radius: var(--radius-xl) var(--radius-xl) 0 0;
        }
        .modal__footer .btn {
          flex: 1;
        }
      }
    `,
  ],
})
export class ApproveRemediationModalComponent {
  readonly action = input<ProposedAction | null>(null);
  readonly loading = input<boolean>(false);
  readonly errorMessage = input<string | null>(null);

  readonly close = output<void>();
  readonly confirm = output<void>();

  protected readonly acknowledged = signal(false);

  protected readonly hasParams = computed(() => {
    const a = this.action();
    return a && Object.keys(a.parameters).length > 0;
  });

  protected readonly params = computed(() => {
    const a = this.action();
    if (!a) return [];
    return Object.entries(a.parameters).map(([key, value]) => ({
      key,
      value: typeof value === 'string' ? value : JSON.stringify(value),
    }));
  });

  protected onClose(): void {
    this.close.emit();
  }

  protected onConfirm(): void {
    if (!this.acknowledged()) return;
    this.confirm.emit();
  }
}
