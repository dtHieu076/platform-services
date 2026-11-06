import { ChangeDetectionStrategy, Component, effect, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

import { ActionTypeLabelPipe } from '../../share/action-type-label.pipe';
import type { PolicyConfig, RemediationActionType } from '../../models';

const ALL_ACTIONS: readonly RemediationActionType[] = [
  'RETRY',
  'RESOLVE_WITH_VARIABLE',
  'CANCEL_INSTANCE',
  'MODIFY_TOKEN',
  'COMPENSATION',
  'CUSTOM_WEBHOOK',
  'ESCALATE',
];

@Component({
  selector: 'app-policy-config-panel',
  standalone: true,
  imports: [FormsModule, TranslatePipe, ActionTypeLabelPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <h2 class="panel__title">{{ 'selfhealing.config.policy.title' | translate }}</h2>
        <p class="panel__subtitle">{{ 'selfhealing.config.policy.subtitle' | translate }}</p>
      </header>

      <div class="panel__body">
        <div class="form-grid-2">
          <label class="field">
            <span class="field__label">{{ 'selfhealing.config.policy.autoApproveMinConfidence' | translate }}</span>
            <input
              type="number"
              class="field__input mono"
              min="0"
              max="1"
              step="0.05"
              [ngModel]="minConfidence()"
              (ngModelChange)="minConfidence.set($event)" />
            <span class="field__hint" [class.field__hint--danger]="minConfidence() < 0.7">
              {{ 'selfhealing.config.policy.confidenceWarn' | translate }}
            </span>
          </label>
          <label class="field">
            <span class="field__label">{{ 'selfhealing.config.policy.maxBlastRadius' | translate }}</span>
            <input
              type="number"
              class="field__input mono"
              min="1"
              [ngModel]="maxBlastRadius()"
              (ngModelChange)="maxBlastRadius.set($event)" />
          </label>
        </div>

        <div class="form-grid-2">
          <label class="field">
            <span class="field__label">{{ 'selfhealing.config.policy.maxAttempts' | translate }}</span>
            <input
              type="number"
              class="field__input mono"
              min="1"
              [ngModel]="maxAttempts()"
              (ngModelChange)="maxAttempts.set($event)" />
          </label>
          <label class="field">
            <span class="field__label">{{ 'selfhealing.config.policy.verificationWindowSeconds' | translate }}</span>
            <input
              type="number"
              class="field__input mono"
              min="10"
              [ngModel]="verificationWindowSeconds()"
              (ngModelChange)="verificationWindowSeconds.set($event)" />
          </label>
        </div>

        <div class="field">
          <span class="field__label">{{ 'selfhealing.config.policy.allowedActions' | translate }}</span>
          <div class="chip-group">
            @for (a of allActions; track a) {
              <button type="button" class="chip" [class.chip--active]="isActive(a)" (click)="toggle(a)">
                {{ a | actionTypeLabel | translate }}
              </button>
            }
          </div>
        </div>

        @if (errorMessage()) {
          <div class="error-banner">{{ errorMessage() }}</div>
        }

        <footer class="panel__footer">
          <button type="button" class="btn btn--primary" [disabled]="saving()" (click)="onSave()">
            {{ (saving() ? 'common.status.saving' : 'common.actions.save') | translate }}
          </button>
        </footer>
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
        padding: var(--space-5) var(--space-7);
        border-bottom: 1px solid var(--color-gray-100);
      }
      .panel__title {
        margin: 0 0 4px;
        font-size: var(--text-lg);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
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
      .panel__footer {
        display: flex;
        justify-content: flex-end;
        padding-top: var(--space-5);
        border-top: 1px solid var(--color-gray-100);
      }
      .form-grid-2 {
        display: grid;
        grid-template-columns: 1fr 1fr;
        gap: var(--space-4);
      }
      .field {
        display: flex;
        flex-direction: column;
        gap: 6px;
        min-width: 0;
      }
      .field__label {
        font-size: var(--text-sm);
        font-weight: var(--weight-semibold);
        color: var(--color-gray-700);
      }
      .field__input {
        width: 100%;
        height: 36px;
        padding: 0 12px;
        border: 1px solid var(--color-gray-300);
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-base);
        background: #fff;
        outline: none;
      }
      .field__input:focus {
        border-color: var(--color-primary);
        box-shadow: var(--shadow-focus-soft);
      }
      .mono {
        font-family: var(--font-mono);
        font-size: var(--text-sm);
      }
      .field__hint {
        font-size: var(--text-xs);
        color: var(--color-gray-500);
      }
      .field__hint--danger {
        color: var(--color-warning);
      }
      .chip-group {
        display: flex;
        flex-wrap: wrap;
        gap: 6px;
        margin-top: 4px;
      }
      .chip {
        display: inline-flex;
        align-items: center;
        height: 30px;
        padding: 0 12px;
        border: 1px solid var(--color-gray-200);
        border-radius: var(--radius-pill);
        background: #fff;
        color: var(--color-gray-600);
        font: inherit;
        font-size: var(--text-sm);
        font-weight: var(--weight-medium);
        cursor: pointer;
      }
      .chip:hover {
        border-color: var(--color-gray-300);
      }
      .chip--active {
        background: var(--color-primary-soft);
        border-color: var(--color-primary-border);
        color: var(--color-primary-dark);
        font-weight: var(--weight-semibold);
      }
      .error-banner {
        padding: var(--space-3) var(--space-4);
        background: var(--color-danger-soft);
        border: 1px solid var(--color-danger-border);
        border-radius: var(--radius-md);
        color: var(--color-danger);
        font-size: var(--text-sm);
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
      @media (max-width: 768px) {
        .form-grid-2 {
          grid-template-columns: 1fr;
        }
      }
    `,
  ],
})
export class PolicyConfigPanelComponent {
  readonly config = input<PolicyConfig | null>(null);
  readonly saving = input<boolean>(false);
  readonly errorMessage = input<string | null>(null);

  readonly save = output<PolicyConfig>();

  protected readonly allActions = ALL_ACTIONS;

  protected readonly minConfidence = signal(0.85);
  protected readonly maxBlastRadius = signal(5);
  protected readonly maxAttempts = signal(3);
  protected readonly verificationWindowSeconds = signal(120);
  protected readonly selectedActions = signal<Set<RemediationActionType>>(new Set());

  private lastPatched: PolicyConfig | null = null;

  constructor() {
    effect(() => {
      const c = this.config();
      if (!c || c === this.lastPatched) return;
      this.lastPatched = c;
      this.minConfidence.set(c.autoApproveMinConfidence);
      this.maxBlastRadius.set(c.autoApproveMaxBlastRadius);
      this.maxAttempts.set(c.maxAttemptsPerFailure);
      this.verificationWindowSeconds.set(c.verificationWindowSeconds);
      this.selectedActions.set(new Set(c.allowedActions));
    });
  }

  protected isActive(a: RemediationActionType): boolean {
    return this.selectedActions().has(a);
  }

  protected toggle(a: RemediationActionType): void {
    this.selectedActions.update((s) => {
      const next = new Set(s);
      if (next.has(a)) next.delete(a);
      else next.add(a);
      return next;
    });
  }

  protected onSave(): void {
    this.save.emit({
      autoApproveMinConfidence: this.minConfidence(),
      autoApproveMaxBlastRadius: this.maxBlastRadius(),
      maxAttemptsPerFailure: this.maxAttempts(),
      verificationWindowSeconds: this.verificationWindowSeconds(),
      allowedActions: Array.from(this.selectedActions()),
    });
  }
}
