import { ChangeDetectionStrategy, Component, effect, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

import type { SelfhealingFeatureFlag } from '../../models';

@Component({
  selector: 'app-feature-flag-panel',
  standalone: true,
  imports: [FormsModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <h2 class="panel__title">{{ 'selfhealing.config.featureFlag.title' | translate }}</h2>
      </header>

      <div class="panel__body">
        <div class="toggle-row">
          <div class="toggle-info">
            <span class="toggle-label">{{ 'selfhealing.config.featureFlag.selfhealingEnabled' | translate }}</span>
            <span class="toggle-hint">{{ 'selfhealing.config.featureFlag.selfhealingHint' | translate }}</span>
          </div>
          <label class="switch">
            <input type="checkbox" [ngModel]="selfhealingEnabled()" (ngModelChange)="selfhealingEnabled.set($event)" />
            <span class="switch__track"></span>
          </label>
        </div>

        <div class="toggle-row">
          <div class="toggle-info">
            <span class="toggle-label">{{ 'selfhealing.config.featureFlag.aiEnabled' | translate }}</span>
            <span class="toggle-hint">{{ 'selfhealing.config.featureFlag.aiHint' | translate }}</span>
          </div>
          <label class="switch">
            <input type="checkbox" [ngModel]="aiEnabled()" (ngModelChange)="aiEnabled.set($event)" />
            <span class="switch__track"></span>
          </label>
        </div>

        @if (!aiEnabled()) {
          <div class="warning-banner">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
              <path
                d="M12 9v2m0 4h.01M10.29 3.86L1.82 18a2 2 0 001.71 3h16.94a2 2 0 001.71-3L13.71 3.86a2 2 0 00-3.42 0z" />
            </svg>
            <span>{{ 'selfhealing.config.featureFlag.degradedBanner' | translate }}</span>
          </div>
        }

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
        margin: 0;
        font-size: var(--text-lg);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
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
      .toggle-row {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: var(--space-5);
        padding: var(--space-4);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
      }
      .toggle-info {
        display: flex;
        flex-direction: column;
        gap: 4px;
      }
      .toggle-label {
        font-size: var(--text-base);
        font-weight: var(--weight-semibold);
        color: var(--color-gray-900);
      }
      .toggle-hint {
        font-size: var(--text-xs);
        color: var(--color-gray-500);
      }
      .switch {
        position: relative;
        display: inline-flex;
        flex-shrink: 0;
        cursor: pointer;
      }
      .switch input {
        position: absolute;
        opacity: 0;
        pointer-events: none;
      }
      .switch__track {
        position: relative;
        display: inline-block;
        width: 42px;
        height: 24px;
        background: var(--color-gray-300);
        border-radius: var(--radius-pill);
        transition: background 150ms;
      }
      .switch__track::after {
        content: '';
        position: absolute;
        top: 3px;
        left: 3px;
        width: 18px;
        height: 18px;
        background: #fff;
        border-radius: 50%;
        box-shadow: 0 1px 3px rgba(0, 0, 0, 0.15);
        transition: transform 150ms;
      }
      .switch input:checked + .switch__track {
        background: var(--color-primary);
      }
      .switch input:checked + .switch__track::after {
        transform: translateX(18px);
      }
      .warning-banner {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        padding: var(--space-3) var(--space-4);
        background: var(--color-warning-soft);
        border: 1px solid var(--color-warning-border);
        border-radius: var(--radius-md);
        color: var(--color-warning);
        font-size: var(--text-sm);
        font-weight: var(--weight-semibold);
      }
      .warning-banner svg {
        width: 18px;
        height: 18px;
        flex-shrink: 0;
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
    `,
  ],
})
export class FeatureFlagPanelComponent {
  readonly config = input<SelfhealingFeatureFlag | null>(null);
  readonly saving = input<boolean>(false);
  readonly errorMessage = input<string | null>(null);

  readonly save = output<SelfhealingFeatureFlag>();

  protected readonly selfhealingEnabled = signal(true);
  protected readonly aiEnabled = signal(true);

  private lastPatched: SelfhealingFeatureFlag | null = null;

  constructor() {
    effect(() => {
      const c = this.config();
      if (!c || c === this.lastPatched) return;
      this.lastPatched = c;
      this.selfhealingEnabled.set(c.selfhealingEnabled);
      this.aiEnabled.set(c.aiEnabled);
    });
  }

  protected onSave(): void {
    this.save.emit({
      selfhealingEnabled: this.someHealingEnabled(),
      aiEnabled: this.aiEnabled(),
    });
  }

  private someHealingEnabled(): boolean {
    return this.selfhealingEnabled();
  }
}
