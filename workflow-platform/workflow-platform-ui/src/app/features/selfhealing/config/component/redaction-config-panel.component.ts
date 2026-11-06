import { ChangeDetectionStrategy, Component, effect, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

import type { RedactionConfig, RedactionRule } from '../../models';

let nextRowId = 1;
interface EditableRule {
  readonly id: number;
  variablePattern: string;
  scope: string;
}

@Component({
  selector: 'app-redaction-config-panel',
  standalone: true,
  imports: [FormsModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <h2 class="panel__title">{{ 'selfhealing.config.redaction.title' | translate }}</h2>
        <p class="panel__subtitle">{{ 'selfhealing.config.redaction.subtitle' | translate }}</p>
      </header>

      <div class="panel__body">
        <label class="check">
          <input type="checkbox" [ngModel]="enabled()" (ngModelChange)="enabled.set($event)" />
          <span>{{ 'selfhealing.config.redaction.enabled' | translate }}</span>
        </label>

        <div class="rules-table">
          <div class="rules-table__head">
            <span class="section-label">{{ 'selfhealing.config.redaction.pattern' | translate }}</span>
            <span class="section-label">{{ 'selfhealing.config.redaction.scope' | translate }}</span>
            <span></span>
          </div>
          @if (rules().length === 0) {
            <p class="empty-note">{{ 'selfhealing.config.redaction.empty' | translate }}</p>
          } @else {
            @for (r of rules(); track r.id) {
              <div class="rules-table__row">
                <input
                  type="text"
                  class="field__input mono"
                  [ngModel]="r.variablePattern"
                  (ngModelChange)="updateRule(r.id, 'variablePattern', $event)"
                  placeholder=".*password.*" />
                <input
                  type="text"
                  class="field__input mono"
                  [ngModel]="r.scope"
                  (ngModelChange)="updateRule(r.id, 'scope', $event)"
                  placeholder="*" />
                <button type="button" class="icon-btn" (click)="removeRule(r.id)" aria-label="Xóa">×</button>
              </div>
            }
          }
        </div>

        <button type="button" class="btn btn--ghost btn--sm" (click)="addRule()">
          + {{ 'selfhealing.config.redaction.addField' | translate }}
        </button>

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
      .check {
        display: inline-flex;
        align-items: center;
        gap: 8px;
        font-size: var(--text-sm);
        color: var(--color-gray-700);
        cursor: pointer;
      }
      .check input {
        accent-color: var(--color-primary);
      }
      .rules-table {
        display: flex;
        flex-direction: column;
        gap: 8px;
      }
      .rules-table__head {
        display: grid;
        grid-template-columns: 2fr 1fr 40px;
        gap: var(--space-3);
      }
      .rules-table__row {
        display: grid;
        grid-template-columns: 2fr 1fr 40px;
        gap: var(--space-3);
        align-items: center;
      }
      .section-label {
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }
      .field__input {
        width: 100%;
        height: 34px;
        padding: 0 10px;
        border: 1px solid var(--color-gray-300);
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-sm);
        background: #fff;
        outline: none;
      }
      .field__input:focus {
        border-color: var(--color-primary);
        box-shadow: var(--shadow-focus-soft);
      }
      .mono {
        font-family: var(--font-mono);
      }
      .icon-btn {
        width: 34px;
        height: 34px;
        display: grid;
        place-items: center;
        border: 1px solid var(--color-gray-200);
        border-radius: var(--radius-md);
        background: #fff;
        color: var(--color-danger);
        font-size: 20px;
        cursor: pointer;
      }
      .icon-btn:hover {
        background: var(--color-danger-soft);
      }
      .empty-note {
        margin: 0;
        padding: var(--space-5);
        text-align: center;
        color: var(--color-gray-500);
        font-size: var(--text-sm);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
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
        gap: 6px;
        height: 36px;
        padding: 0 var(--space-6);
        border: 1px solid transparent;
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-base);
        font-weight: var(--weight-semibold);
        cursor: pointer;
      }
      .btn--sm {
        height: 30px;
        padding: 0 var(--space-4);
        font-size: var(--text-sm);
        align-self: flex-start;
      }
      .btn--ghost {
        background: transparent;
        color: var(--color-gray-600);
      }
      .btn--ghost:hover {
        background: var(--color-gray-100);
      }
      .btn--primary {
        background: var(--color-primary);
        color: #fff;
      }
      .btn--primary:hover:not(:disabled) {
        background: var(--color-primary-dark);
      }
      .btn:disabled {
        opacity: 0.5;
        cursor: not-allowed;
      }
    `,
  ],
})
export class RedactionConfigPanelComponent {
  readonly config = input<RedactionConfig | null>(null);
  readonly saving = input<boolean>(false);
  readonly errorMessage = input<string | null>(null);

  readonly save = output<RedactionConfig>();

  protected readonly enabled = signal(true);
  protected readonly rules = signal<EditableRule[]>([]);

  private lastPatched: RedactionConfig | null = null;

  constructor() {
    effect(() => {
      const c = this.config();
      if (!c || c === this.lastPatched) return;
      this.lastPatched = c;
      this.enabled.set(c.enabled);
      this.rules.set(c.rules.map((r) => ({ id: nextRowId++, variablePattern: r.variablePattern, scope: r.scope })));
    });
  }

  protected addRule(): void {
    this.rules.update((list) => [...list, { id: nextRowId++, variablePattern: '', scope: '*' }]);
  }

  protected removeRule(id: number): void {
    this.rules.update((list) => list.filter((r) => r.id !== id));
  }

  protected updateRule(id: number, field: 'variablePattern' | 'scope', value: string): void {
    this.rules.update((list) => list.map((r) => (r.id === id ? { ...r, [field]: value } : r)));
  }

  protected onSave(): void {
    const payload: RedactionRule[] = this.rules()
      .filter((r) => r.variablePattern.trim())
      .map((r) => ({
        id: String(r.id),
        variablePattern: r.variablePattern.trim(),
        scope: r.scope.trim() || '*',
      }));
    this.save.emit({ enabled: this.enabled(), rules: payload });
  }
}
