import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

import type {
  ClassificationSource,
  FailureListFilter,
  FailureSeverity,
  FailureStatus,
  FailureType,
} from '../../models';

@Component({
  selector: 'app-failure-filters',
  standalone: true,
  imports: [FormsModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="toolbar-card">
      <div class="toolbar-section">
        <label class="section-label">{{ 'selfhealing.failures.filters.status' | translate }}</label>
        <div class="chip-group">
          @for (opt of statusOptions; track opt.value) {
            <button
              type="button"
              class="chip"
              [class.chip--active]="isStatusActive(opt.value)"
              (click)="toggleStatus(opt.value)">
              <span class="chip__dot"></span>
              {{ opt.labelKey | translate }}
            </button>
          }
        </div>
      </div>

      <div class="toolbar-grid">
        <div class="filter">
          <label class="section-label">{{ 'selfhealing.failures.filters.type' | translate }}</label>
          <div class="chip-group">
            @for (opt of typeOptions; track opt.value) {
              <button
                type="button"
                class="chip chip--sm"
                [class.chip--active]="isTypeActive(opt.value)"
                (click)="toggleType(opt.value)">
                {{ opt.labelKey | translate }}
              </button>
            }
          </div>
        </div>

        <div class="filter">
          <label class="section-label">{{ 'selfhealing.failures.filters.severity' | translate }}</label>
          <div class="chip-group">
            @for (opt of severityOptions; track opt.value) {
              <button
                type="button"
                class="chip chip--sm"
                [class.chip--active]="isSeverityActive(opt.value)"
                (click)="toggleSeverity(opt.value)">
                {{ opt.labelKey | translate }}
              </button>
            }
          </div>
        </div>

        <div class="filter">
          <label class="section-label">{{ 'selfhealing.failures.filters.source' | translate }}</label>
          <select
            class="filter__select"
            [ngModel]="filter().classificationSource ?? ''"
            (ngModelChange)="onSourceChange($event)">
            <option value="">—</option>
            @for (opt of sourceOptions; track opt.value) {
              <option [value]="opt.value">{{ opt.labelKey | translate }}</option>
            }
          </select>
        </div>
      </div>

      <div class="toolbar-footer">
        <label class="check">
          <input
            type="checkbox"
            [ngModel]="filter().hasAiSuggestion ?? false"
            (ngModelChange)="onAiSuggestionChange($event)" />
          <span>{{ 'selfhealing.failures.filters.hasAiSuggestion' | translate }}</span>
        </label>
        <button type="button" class="btn btn--ghost btn--sm" (click)="onClear()">
          {{ 'selfhealing.failures.filters.clear' | translate }}
        </button>
      </div>
    </div>
  `,
  styles: [
    `
      .toolbar-card {
        display: flex;
        flex-direction: column;
        gap: var(--space-6);
        padding: var(--space-6) var(--space-7);
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-lg);
        box-shadow: var(--shadow-sm);
        min-width: 0;
      }
      .toolbar-section {
        display: flex;
        flex-direction: column;
        gap: 6px;
      }
      .toolbar-grid {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
        gap: var(--space-6);
        align-items: start;
      }
      .filter {
        display: flex;
        flex-direction: column;
        gap: 6px;
        min-width: 0;
      }
      .toolbar-footer {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: var(--space-4);
        padding-top: var(--space-5);
        border-top: 1px solid var(--color-gray-100);
      }

      .section-label {
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }

      .chip-group {
        display: flex;
        flex-wrap: wrap;
        gap: 6px;
      }
      .chip {
        display: inline-flex;
        align-items: center;
        gap: 6px;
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
        transition: all 120ms ease;
      }
      .chip--sm {
        height: 26px;
        padding: 0 10px;
        font-size: var(--text-xs);
      }
      .chip__dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: currentColor;
        opacity: 0.6;
        flex-shrink: 0;
      }
      .chip:hover {
        border-color: var(--color-gray-300);
        color: var(--color-gray-800);
      }
      .chip--active {
        background: var(--color-primary-soft);
        border-color: var(--color-primary-border);
        color: var(--color-primary-dark);
        font-weight: var(--weight-semibold);
      }
      .chip--active .chip__dot {
        opacity: 1;
      }

      .filter__select {
        width: 100%;
        height: 36px;
        padding: 0 12px;
        border: 1px solid var(--color-gray-300);
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-base);
        background: #fff;
        color: var(--color-gray-900);
        cursor: pointer;
        outline: none;
        transition: border-color 150ms var(--easing-standard);
      }
      .filter__select:focus {
        border-color: var(--color-primary);
        box-shadow: var(--shadow-focus-soft);
      }

      .check {
        display: inline-flex;
        align-items: center;
        gap: 8px;
        font-size: var(--text-sm);
        color: var(--color-gray-700);
        cursor: pointer;
        user-select: none;
      }
      .check input {
        accent-color: var(--color-primary);
      }

      .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        gap: 6px;
        height: 30px;
        padding: 0 12px;
        border: 1px solid transparent;
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-sm);
        font-weight: var(--weight-semibold);
        cursor: pointer;
        transition: all 150ms var(--easing-standard);
      }
      .btn--ghost {
        background: transparent;
        color: var(--color-gray-600);
      }
      .btn--ghost:hover {
        background: var(--color-gray-100);
        color: var(--color-gray-900);
      }
    `,
  ],
})
export class FailureFiltersComponent {
  readonly filter = input.required<FailureListFilter>();
  readonly filterChange = output<Partial<FailureListFilter>>();

  protected readonly statusOptions: readonly { value: FailureStatus; labelKey: string }[] = [
    { value: 'DETECTED', labelKey: 'selfhealing.status.detected' },
     { value: 'INVESTIGATING',    labelKey: 'selfhealing.status.investigating' },
    { value: 'AWAITING_APPROVAL', labelKey: 'selfhealing.status.awaitingApproval' },
    { value: 'REMEDIATING', labelKey: 'selfhealing.status.remediating' },
    { value: 'VERIFYING', labelKey: 'selfhealing.status.verifying' },
    { value: 'RESOLVED', labelKey: 'selfhealing.status.resolved' },
    { value: 'ESCALATED', labelKey: 'selfhealing.status.escalated' },
  ];

  protected readonly typeOptions: readonly { value: FailureType; labelKey: string }[] = [
    { value: 'JOB_FAILED', labelKey: 'selfhealing.type.jobFailed' },
    { value: 'INCIDENT', labelKey: 'selfhealing.type.incident' },
    { value: 'STUCK', labelKey: 'selfhealing.type.stuck' },
    { value: 'WORKER_SILENT', labelKey: 'selfhealing.type.workerSilent' },
  ];

  protected readonly severityOptions: readonly { value: FailureSeverity; labelKey: string }[] = [
    { value: 'LOW', labelKey: 'selfhealing.severity.low' },
    { value: 'MEDIUM', labelKey: 'selfhealing.severity.medium' },
    { value: 'HIGH', labelKey: 'selfhealing.severity.high' },
    { value: 'CRITICAL', labelKey: 'selfhealing.severity.critical' },
  ];

  protected readonly sourceOptions: readonly { value: ClassificationSource; labelKey: string }[] = [
    { value: 'CATALOG', labelKey: 'selfhealing.source.catalog' },
    { value: 'LLM', labelKey: 'selfhealing.source.ai' },
    { value: 'RULE', labelKey: 'selfhealing.source.rule' },
    { value: 'MANUAL', labelKey: 'selfhealing.source.manual' },
  ];

  protected isStatusActive(v: FailureStatus): boolean {
    return (this.filter().status ?? []).includes(v);
  }
  protected isTypeActive(v: FailureType): boolean {
    return (this.filter().type ?? []).includes(v);
  }
  protected isSeverityActive(v: FailureSeverity): boolean {
    return (this.filter().severity ?? []).includes(v);
  }

  protected toggleStatus(value: FailureStatus): void {
    const current = this.filter().status ?? [];
    const next = current.includes(value) ? current.filter((s) => s !== value) : [...current, value];
    this.filterChange.emit({ status: next.length ? next : undefined });
  }

  protected toggleType(value: FailureType): void {
    const current = this.filter().type ?? [];
    const next = current.includes(value) ? current.filter((t) => t !== value) : [...current, value];
    this.filterChange.emit({ type: next.length ? next : undefined });
  }

  protected toggleSeverity(value: FailureSeverity): void {
    const current = this.filter().severity ?? [];
    const next = current.includes(value) ? current.filter((s) => s !== value) : [...current, value];
    this.filterChange.emit({ severity: next.length ? next : undefined });
  }

  protected onSourceChange(value: string): void {
    this.filterChange.emit({
      classificationSource: value ? (value as ClassificationSource) : undefined,
    });
  }

  protected onAiSuggestionChange(value: boolean): void {
    this.filterChange.emit({ hasAiSuggestion: value || undefined });
  }

  protected onClear(): void {
    this.filterChange.emit({
      status: undefined,
      type: undefined,
      severity: undefined,
      classificationSource: undefined,
      hasAiSuggestion: undefined,
      page: 1,
    });
  }
}
