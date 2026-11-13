import { ChangeDetectionStrategy, Component, effect, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import type { PerformanceAlertConfig } from '../../models';

@Component({
  selector: 'app-notification-config-panel',
  standalone: true,
  imports: [FormsModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <h2 class="panel__title">{{ 'selfhealing.performance.notification.title' | translate }}</h2>
        <p class="panel__subtitle">{{ 'selfhealing.performance.notification.subtitle' | translate }}</p>
      </header>
      <div class="panel__body">
        <label class="toggle">
          <input type="checkbox" [ngModel]="enabled()" (ngModelChange)="enabled.set($event)" />
          <span>{{ 'selfhealing.performance.notification.enable' | translate }}</span>
        </label>
        @if (enabled()) {
          <p class="hint">{{ 'selfhealing.performance.notification.hint' | translate }}</p>
        } @else {
          <p class="hint hint--warning">{{ 'selfhealing.performance.notification.disabledHint' | translate }}</p>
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
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: var(--radius-xl);
        overflow: hidden;
      }
      .panel__header {
        padding: var(--space-5) var(--space-7);
        border-bottom: 1px solid var(--line-soft);
      }
      .panel__title {
        margin: 0 0 4px;
        font-size: var(--text-lg);
        font-weight: 500;
        color: var(--ink);
      }
      .panel__subtitle {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--muted);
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
        padding-top: var(--space-4);
        border-top: 1px solid var(--line-soft);
      }
      .toggle {
        display: inline-flex;
        align-items: center;
        gap: 8px;
        font-size: var(--text-base);
        color: var(--ink);
        cursor: pointer;
      }
      .toggle input {
        accent-color: var(--ink-strong);
      }
      .hint {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--muted);
      }
      .hint--warning {
        color: var(--warning);
      }
      .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        height: 36px;
        padding: 0 var(--space-6);
        border-radius: var(--radius-md);
        font-weight: 500;
        cursor: pointer;
      }
      .btn--primary {
        background: var(--ink-strong);
        color: #fff;
        border: 0;
      }
      .btn:disabled {
        opacity: 0.5;
        cursor: not-allowed;
      }
    `,
  ],
})
export class NotificationConfigPanelComponent {
  readonly config = input<PerformanceAlertConfig | null>(null);
  readonly saving = input<boolean>(false);
  readonly save = output<PerformanceAlertConfig>();

  protected readonly enabled = signal(true);

  private lastPatched: PerformanceAlertConfig | null = null;

  constructor() {
    effect(() => {
      const c = this.config();
      if (!c || c === this.lastPatched) return;
      this.lastPatched = c;
      this.enabled.set(c.enabled);
    });
  }

  protected onSave(): void {
    const c = this.config();
    this.save.emit({
      enabled: this.enabled(),
      channels: c?.channels ?? ['webhook'],
      webhookIds: c?.webhookIds ?? [],
      minSeverity: c?.minSeverity ?? 'NEW',
    });
  }
}
