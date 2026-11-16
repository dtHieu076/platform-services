import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';

import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { DiagnosisBadgeComponent } from './diagnosis-badge.component';
import type { PerformanceFeedback, PerformanceInsightListItem, PerformanceInsightStatus } from '../../models';

@Component({
  selector: 'app-performance-insight-card',
  standalone: true,
  imports: [RouterLink, TranslatePipe, DateRelativePipe, DiagnosisBadgeComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <article class="card" [class.card--terminal]="isTerminal()">
      <header class="card__head">
        <div class="card__badges">
          <app-diagnosis-badge [diagnosis]="item().diagnosisType" />
          <span class="status-pill" [class]="'status-pill--' + statusTone()">
            <span class="status-pill__dot" aria-hidden="true"></span>
            {{ statusLabelKey() | translate }}
          </span>
        </div>
        <span class="card__time">{{ item().createdAt | dateRelative }}</span>
      </header>

      <div class="card__body">
        <h3 class="card__title">
          <code class="card__element-id">{{ item().elementId }}</code>
        </h3>
        <p class="card__meta">
          <span>{{ item().processKey }}</span>
          @if (!isInformational()) {
            <span class="card__meta-sep">·</span>
            <span>{{ 'selfhealing.performance.window' | translate }} {{ windowMinutes() }}m</span>
          }
        </p>

        <div class="card__signals">
          <span class="card__signals-badge" [class.card__signals-badge--warning]="item().anomalySignalCount > 0">
            {{ item().anomalySignalCount }}/{{ item().totalSignalCount }}
            {{ 'selfhealing.performance.signalsAnomalous' | translate }}
          </span>
          @if (item().topSignalLabel; as topLabel) {
            <span class="card__top-signal">
              · {{ topLabel }}
              <strong>{{ topZDisplay() }}</strong>
            </span>
          }
        </div>

        @if (item().topCorrelation; as correlation) {
          <div class="card__correlation">
            <span class="card__correlation-label">
              {{ 'selfhealing.performance.section.correlatedChanges' | translate }}:
            </span>
            <span class="card__correlation-value">
              {{ humanizeChangeType(correlation.changeType) }}
              · {{ correlation.timeDeltaMinutes }}m · score {{ correlation.correlationScore.toFixed(2) }}
            </span>
            @if (item().correlatedChangeCount > 1) {
              <span class="card__correlation-more">+{{ item().correlatedChangeCount - 1 }}</span>
            }
          </div>
        }

        @if (item().suggestedActionDetail) {
          <p class="card__suggestion">{{ item().suggestedActionDetail }}</p>
        }
      </div>

      <footer class="card__footer">
        <a class="btn btn--secondary btn--sm" [routerLink]="['/selfhealing/performance-insights', item().id]">
          {{ 'selfhealing.performance.viewDetail' | translate }}
        </a>
        <div class="card__feedback">
          <button
            type="button"
            class="link-btn"
            [disabled]="isTerminal() || feedbackSubmitting()"
            (click)="onFeedback('USEFUL')">
            {{ 'selfhealing.performance.feedback.useful' | translate }}
          </button>
          <button
            type="button"
            class="link-btn"
            [disabled]="isTerminal() || feedbackSubmitting()"
            (click)="onFeedback('FALSE_ALARM')">
            {{ 'selfhealing.performance.feedback.falseAlarm' | translate }}
          </button>
          <button
            type="button"
            class="link-btn"
            [disabled]="isTerminal() || feedbackSubmitting()"
            (click)="onFeedback('DISMISSED')">
            {{ 'selfhealing.performance.feedback.dismissed' | translate }}
          </button>
        </div>
      </footer>
    </article>
  `,
  styles: [
    `
      :host {
        display: block;
      }
      .card {
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
        padding: var(--space-6) var(--space-7);
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: var(--radius-xl);
        transition: border-color 150ms var(--easing-standard);
        min-width: 0;
      }
      .card:hover {
        border-color: #a8b4c4;
      }
      .card--terminal {
        opacity: 0.75;
      }

      .card__head {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: var(--space-4);
        flex-wrap: wrap;
      }
      .card__badges {
        display: flex;
        align-items: center;
        gap: var(--space-5);
        flex-wrap: wrap;
      }
      .card__time {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        color: var(--muted);
        font-variant-numeric: tabular-nums;
        white-space: nowrap;
      }

      .status-pill {
        display: inline-flex;
        align-items: center;
        gap: var(--space-3);
        padding: 0;
        background: transparent;
        font-family: var(--font-sans);
        font-size: var(--text-sm);
        font-weight: var(--weight-medium);
        white-space: nowrap;
        color: var(--muted);
      }
      .status-pill__dot {
        width: 5px;
        height: 5px;
        border-radius: 50%;
        background: currentColor;
        flex-shrink: 0;
      }
      .status-pill--active {
        color: var(--info);
      }
      .status-pill--success {
        color: var(--success);
      }
      .status-pill--danger {
        color: var(--danger);
      }
      .status-pill--neutral {
        color: var(--muted);
      }

      .card__body {
        display: flex;
        flex-direction: column;
        gap: var(--space-4);
      }
      .card__title {
        margin: 0;
        font-size: var(--text-md);
        font-weight: 600;
        color: var(--ink);
      }
      .card__element-id {
        font-family: var(--font-mono);
        font-size: var(--text-md);
        font-weight: 600;
        color: var(--ink-strong);
        background: var(--color-primary-soft);
        padding: 2px 8px;
        border-radius: var(--radius-sm);
      }
      .card__meta {
        margin: 0;
        display: flex;
        flex-wrap: wrap;
        align-items: center;
        gap: 6px;
        font-size: var(--text-sm);
        color: var(--muted);
      }
      .card__meta-sep {
        color: var(--line);
      }

      .card__signals {
        display: flex;
        flex-wrap: wrap;
        align-items: center;
        gap: 6px;
        font-size: var(--text-sm);
      }
      .card__signals-badge {
        display: inline-flex;
        align-items: center;
        padding: 2px 8px;
        border-radius: var(--radius-sm);
        background: var(--surface-soft);
        border: 1px solid var(--line);
        color: var(--muted);
        font-weight: 500;
        font-variant-numeric: tabular-nums;
      }
      .card__signals-badge--warning {
        color: var(--warning);
        border-color: var(--warning-border);
        background: var(--warning-soft);
      }
      .card__top-signal {
        color: var(--muted);
        font-size: var(--text-sm);
      }
      .card__top-signal strong {
        color: var(--danger);
        font-weight: 600;
        font-variant-numeric: tabular-nums;
      }

      .card__correlation {
        display: flex;
        flex-wrap: wrap;
        align-items: baseline;
        gap: 6px;
        padding: var(--space-3) var(--space-4);
        background: var(--surface-soft);
        border-radius: var(--radius-md);
        font-size: var(--text-sm);
      }
      .card__correlation-label {
        color: var(--muted);
        font-weight: 500;
      }
      .card__correlation-value {
        color: var(--ink);
        font-weight: 600;
      }
      .card__correlation-more {
        color: var(--muted);
        font-size: var(--text-xs);
      }

      .card__suggestion {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--ink);
        line-height: var(--leading-relaxed);
      }

      .card__footer {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: var(--space-4);
        padding-top: var(--space-4);
        border-top: 1px solid var(--line-soft);
        flex-wrap: wrap;
      }
      .card__feedback {
        display: flex;
        gap: var(--space-5);
      }
      .link-btn {
        background: transparent;
        border: 0;
        padding: 0;
        color: var(--accent-ink);
        font-family: var(--font-sans);
        font-size: var(--text-sm);
        font-weight: 500;
        cursor: pointer;
      }
      .link-btn:hover:not(:disabled) {
        text-decoration: underline;
        text-underline-offset: 4px;
      }
      .link-btn:disabled {
        opacity: 0.4;
        cursor: not-allowed;
        color: var(--muted);
      }
    `,
  ],
})
export class PerformanceInsightCardComponent {
  readonly item = input.required<PerformanceInsightListItem>();
  readonly feedbackSubmitting = input<boolean>(false);
  readonly feedbackSelected = output<PerformanceFeedback>();

  protected readonly isTerminal = computed(
    () =>
      this.item().status === 'ACTIONED' || this.item().status === 'DISMISSED' || this.item().status === 'FALSE_ALARM',
  );

  protected readonly statusLabelKey = computed(() => statusKey(this.item().status));
  protected readonly statusTone = computed(() => statusTone(this.item().status));

  protected readonly isInformational = computed(
    () =>
      this.item().diagnosisType === 'DEGRADING_TREND' ||
      this.item().diagnosisType === 'IDLE_WORKER' ||
      this.item().diagnosisType === 'UNUSED_ELEMENT',
  );

  protected readonly windowMinutes = computed(() => {
    const item = this.item();
    const start = new Date(item.timeWindowStart).getTime();
    const end = new Date(item.timeWindowEnd).getTime();
    return Math.round((end - start) / 60_000);
  });

  protected readonly topZDisplay = computed(() => {
    const z = this.item().topSignalZ;
    if (z == null) return '';
    return z >= 0 ? `z=+${z.toFixed(2)}` : `z=−${Math.abs(z).toFixed(2)}`;
  });

  protected onFeedback(feedback: PerformanceFeedback): void {
    this.feedbackSelected.emit(feedback);
  }

  protected humanizeChangeType(type: string): string {
    switch (type) {
      case 'PROCESS_DEPLOYED':
      case 'PROCESS_DEPLOY':
        return 'Deploy';
      case 'WORKER_VERSION_CHANGED':
        return 'Worker change';
      case 'CONFIG_CHANGED':
        return 'Config change';
      case 'TOPIC_CONFIG_CHANGED':
        return 'Topic config';
      case 'SECRET_ROTATED':
        return 'Secret rotation';
      default:
        return type;
    }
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

function statusTone(status: PerformanceInsightStatus): string {
  switch (status) {
    case 'NEW':
      return 'active';
    case 'ACKNOWLEDGED':
      return 'active';
    case 'ACTIONED':
      return 'success';
    case 'DISMISSED':
      return 'neutral';
    case 'FALSE_ALARM':
      return 'danger';
    default:
      return 'neutral';
  }
}
