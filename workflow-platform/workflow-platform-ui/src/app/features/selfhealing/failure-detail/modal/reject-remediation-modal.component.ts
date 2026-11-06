import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

import { ActionTypeLabelPipe } from '../../share/action-type-label.pipe';
import type { ProposedAction } from '../../models';

@Component({
  selector: 'app-reject-remediation-modal',
  standalone: true,
  imports: [FormsModule, TranslatePipe, ActionTypeLabelPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="modal-overlay" (click)="onClose()">
      <div class="modal" (click)="$event.stopPropagation()">
        <header class="modal__header">
          <div>
            <h2 class="modal__title">{{ 'selfhealing.approval.rejectTitle' | translate }}</h2>
            <p class="modal__subtitle">{{ 'selfhealing.approval.rejectSubtitle' | translate }}</p>
          </div>
          <button type="button" class="modal__close" (click)="onClose()" aria-label="Đóng">×</button>
        </header>

        <div class="modal__body">
          @if (errorMessage()) {
            <div class="error-banner">{{ errorMessage() }}</div>
          }

          @if (action(); as a) {
            <div class="info">
              <span class="info__label">{{ 'selfhealing.approval.actionToReject' | translate }}:</span>
              <strong>{{ a.actionType | actionTypeLabel | translate }}</strong>
            </div>
          }

          <label class="field">
            <span class="field__label">
              {{ 'selfhealing.approval.reason' | translate }}
              <span class="required">*</span>
            </span>
            <textarea
              class="field__textarea"
              [ngModel]="reason()"
              (ngModelChange)="reason.set($event)"
              rows="3"
              [placeholder]="'selfhealing.approval.reasonPlaceholder' | translate"></textarea>
            <span class="field__hint">{{ reasonLength() }}/10</span>
          </label>
        </div>

        <footer class="modal__footer">
          <button type="button" class="btn btn--secondary" [disabled]="loading()" (click)="onClose()">
            {{ 'common.actions.cancel' | translate }}
          </button>
          <button type="button" class="btn btn--danger" [disabled]="!canSubmit() || loading()" (click)="onConfirm()">
            {{ (loading() ? 'common.status.saving' : 'selfhealing.approval.confirmReject') | translate }}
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
        gap: var(--space-2);
        align-items: baseline;
        padding: var(--space-3) var(--space-4);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        font-size: var(--text-sm);
      }
      .info__label {
        color: var(--color-gray-500);
      }
      .field {
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
      }
      .field__label {
        font-size: var(--text-sm);
        font-weight: var(--weight-semibold);
        color: var(--color-gray-700);
      }
      .required {
        color: var(--color-danger);
      }
      .field__textarea {
        width: 100%;
        padding: 9px 12px;
        border: 1px solid var(--color-gray-300);
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-base);
        resize: vertical;
        min-height: 88px;
        outline: none;
        transition: border-color 150ms var(--easing-standard);
      }
      .field__textarea:focus {
        border-color: var(--color-primary);
        box-shadow: var(--shadow-focus-soft);
      }
      .field__hint {
        font-size: var(--text-xs);
        color: var(--color-gray-500);
        text-align: right;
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
      .btn--danger {
        background: #fff;
        color: var(--color-danger);
        border-color: var(--color-danger-border);
      }
      .btn--danger:hover:not(:disabled) {
        background: var(--color-danger-soft);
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
export class RejectRemediationModalComponent {
  readonly action = input<ProposedAction | null>(null);
  readonly loading = input<boolean>(false);
  readonly errorMessage = input<string | null>(null);

  readonly close = output<void>();
  readonly confirm = output<string>();

  protected readonly reason = signal('');

  protected readonly reasonLength = computed(() => this.reason().trim().length);
  protected readonly canSubmit = computed(() => this.reasonLength() >= 10);

  protected onClose(): void {
    this.close.emit();
  }

  protected onConfirm(): void {
    if (!this.canSubmit()) return;
    this.confirm.emit(this.reason().trim());
  }
}
