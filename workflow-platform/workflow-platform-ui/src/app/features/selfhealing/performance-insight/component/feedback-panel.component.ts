import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import type { PerformanceFeedback, PerformanceInsightStatus } from '../../models';

interface FeedbackOption {
  readonly value: PerformanceFeedback;
  readonly labelKey: string;
}

@Component({
  selector: 'app-feedback-panel',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel" role="group" [attr.aria-label]="'selfhealing.performance.section.feedback' | translate">
      <header class="panel__header">
        <h2 class="panel__title">{{ 'selfhealing.performance.section.feedback' | translate }}</h2>
        <span class="panel__status">
          {{ 'selfhealing.performance.currentStatus' | translate }}:
          <strong>{{ statusLabelKey() | translate }}</strong>
        </span>
      </header>

      <div class="panel__body">
        <p class="prompt">{{ 'selfhealing.performance.feedbackPrompt' | translate }}</p>

        <div class="feedback-actions">
          @for (option of options; track option.value) {
            <button
              type="button"
              class="btn btn--sm"
              [class.btn--secondary]="option.value !== currentFeedback()"
              [class.btn--primary]="option.value === currentFeedback()"
              [disabled]="isDisabled(option.value)"
              (click)="onSelect(option.value)">
              {{ option.labelKey | translate }}
            </button>
          }
        </div>

        @if (errorMessage()) {
          <div class="feedback-error">{{ errorMessage() }}</div>
        }

        @if (submitting()) {
          <p class="feedback-note">{{ 'selfhealing.performance.feedbackSubmitting' | translate }}</p>
        } @else if (lastSubmittedAt(); as at) {
          <p class="feedback-note">
            {{ 'selfhealing.performance.feedbackThankYou' | translate }}
            · {{ at }}
          </p>
        }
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
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: var(--space-4);
        padding: var(--space-5) var(--space-7);
        border-bottom: 1px solid var(--line-soft);
        flex-wrap: wrap;
      }
      .panel__title {
        margin: 0;
        font-family: var(--font-display);
        font-size: var(--text-xl);
        font-weight: 500;
        color: var(--ink);
      }
      .panel__status {
        font-size: var(--text-xs);
        color: var(--muted);
      }
      .panel__status strong {
        color: var(--ink);
        font-weight: 600;
      }
      .panel__body {
        padding: var(--space-6) var(--space-7);
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
      }
      .prompt {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--ink);
      }
      .feedback-actions {
        display: flex;
        flex-wrap: wrap;
        gap: var(--space-4);
      }
      .feedback-error {
        padding: var(--space-3) var(--space-4);
        background: var(--danger-soft);
        border: 1px solid var(--danger-border);
        border-radius: var(--radius-md);
        color: var(--danger);
        font-size: var(--text-sm);
      }
      .feedback-note {
        margin: 0;
        font-size: var(--text-xs);
        color: var(--muted);
        font-style: italic;
      }
    `,
  ],
})
export class FeedbackPanelComponent {
  readonly status = input.required<PerformanceInsightStatus>();
  readonly currentFeedback = input<PerformanceFeedback | null>(null);
  readonly submitting = input<boolean>(false);
  readonly errorMessage = input<string | null>(null);
  readonly lastSubmittedAt = input<string | null>(null);

  readonly feedbackSelected = output<PerformanceFeedback>();

  protected readonly options: readonly FeedbackOption[] = [
    { value: 'USEFUL', labelKey: 'selfhealing.performance.feedback.useful' },
    { value: 'ACKNOWLEDGED', labelKey: 'selfhealing.performance.feedback.acknowledged' },
    { value: 'FALSE_ALARM', labelKey: 'selfhealing.performance.feedback.falseAlarm' },
    { value: 'DISMISSED', labelKey: 'selfhealing.performance.feedback.dismissed' },
  ];

  protected readonly statusLabelKey = computed(() => statusKey(this.status()));

  protected isDisabled(option: PerformanceFeedback): boolean {
    if (this.submitting()) return true;
    const current = this.currentFeedback();
    if (current === option) return true;
    if (option === 'ACKNOWLEDGED' && this.status() === 'ACKNOWLEDGED') return true;
    return false;
  }

  protected onSelect(feedback: PerformanceFeedback): void {
    this.feedbackSelected.emit(feedback);
  }
}

function statusKey(status: PerformanceInsightStatus): string {
  switch (status) {
    case 'NEW':
      return 'selfhealing.performance.status.new';
    case 'ACKNOWLEDGED':
      return 'selfhealing.performance.status.acknowledged';
    case 'ACTIONED':
      return 'selfhealing.performance.status.actioned';
    case 'DISMISSED':
      return 'selfhealing.performance.status.dismissed';
    case 'FALSE_ALARM':
      return 'selfhealing.performance.status.falseAlarm';
    default:
      return '';
  }
}
