import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import type { CorrelatedChange } from '../../models';

@Component({
  selector: 'app-correlated-changes-timeline',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <h2 class="panel__title">
          {{ 'selfhealing.performance.section.correlatedChanges' | translate }}
        </h2>
        <span class="panel__meta">
          {{ changes().length }} {{ 'selfhealing.performance.changesDetected' | translate }}
        </span>
      </header>

      <div class="panel__body">
        @if (changes().length === 0) {
          <p class="empty-note">{{ 'selfhealing.performance.noCorrelation' | translate }}</p>
        } @else {
          <ol class="timeline">
            @for (row of rows(); track row.change.changeEventId) {
              <li class="timeline-item" [class.timeline-item--strong]="row.isStrong" [attr.aria-label]="row.ariaLabel">
                <span class="timeline-item__marker" aria-hidden="true"></span>
                <div class="timeline-item__content">
                  <div class="timeline-item__head">
                    <span class="timeline-item__type">{{ row.changeTypeLabel }}</span>
                    <span class="timeline-item__delta">
                      {{ row.deltaDisplay }}
                    </span>
                  </div>
                  <div class="timeline-item__meta">
                    <span class="timeline-item__score">
                      {{ 'selfhealing.performance.correlationScore' | translate }}:
                      <strong>{{ row.scoreDisplay }}</strong>
                    </span>
                    @if (row.isStrong) {
                      <span class="timeline-item__badge">
                        {{ 'selfhealing.performance.strongCorrelation' | translate }}
                      </span>
                    }
                  </div>
                </div>
              </li>
            }
          </ol>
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
      }
      .panel__title {
        margin: 0;
        font-family: var(--font-display);
        font-size: var(--text-xl);
        font-weight: 500;
        color: var(--ink);
      }
      .panel__meta {
        font-size: var(--text-xs);
        color: var(--muted);
        font-variant-numeric: tabular-nums;
      }
      .panel__body {
        padding: var(--space-6) var(--space-7);
      }
      .empty-note {
        margin: 0;
        padding: var(--space-6);
        background: var(--surface-soft);
        border-radius: var(--radius-md);
        color: var(--muted);
        font-size: var(--text-sm);
        text-align: center;
      }

      .timeline {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: 0;
        position: relative;
      }
      .timeline::before {
        content: '';
        position: absolute;
        top: 12px;
        bottom: 12px;
        left: 7px;
        width: 1px;
        background: var(--line);
      }

      .timeline-item {
        display: flex;
        gap: var(--space-5);
        padding: var(--space-4) 0;
        position: relative;
      }
      .timeline-item__marker {
        flex-shrink: 0;
        width: 15px;
        height: 15px;
        border-radius: 50%;
        background: var(--surface);
        border: 2px solid var(--muted);
        margin-top: 2px;
        position: relative;
        z-index: 1;
      }
      .timeline-item--strong .timeline-item__marker {
        border-color: var(--danger);
        background: var(--danger-soft);
      }

      .timeline-item__content {
        flex: 1;
        min-width: 0;
        display: flex;
        flex-direction: column;
        gap: 4px;
      }
      .timeline-item__head {
        display: flex;
        justify-content: space-between;
        align-items: baseline;
        gap: var(--space-3);
        flex-wrap: wrap;
      }
      .timeline-item__type {
        font-family: var(--font-sans);
        font-size: var(--text-sm);
        font-weight: 600;
        color: var(--ink);
      }
      .timeline-item__delta {
        font-size: var(--text-xs);
        color: var(--muted);
        font-variant-numeric: tabular-nums;
      }
      .timeline-item__meta {
        display: flex;
        align-items: center;
        gap: var(--space-4);
        font-size: var(--text-xs);
        color: var(--muted);
        flex-wrap: wrap;
      }
      .timeline-item__score strong {
        color: var(--ink);
        font-weight: 600;
        font-variant-numeric: tabular-nums;
      }
      .timeline-item__badge {
        padding: 1px 8px;
        border-radius: var(--radius-sm);
        background: var(--danger-soft);
        color: var(--danger);
        font-size: var(--text-2xs);
        font-weight: 600;
        text-transform: uppercase;
        letter-spacing: 0.04em;
      }
    `,
  ],
})
export class CorrelatedChangesTimelineComponent {
  readonly changes = input.required<readonly CorrelatedChange[]>();

  protected readonly rows = computed(() => {
    return this.changes().map((change) => {
      const isStrong = change.correlationScore >= 0.7;
      const scoreDisplay = change.correlationScore.toFixed(2);
      const deltaDisplay =
        change.timeDeltaMinutes === 0 ? 'vừa xảy ra' : `${Math.abs(change.timeDeltaMinutes)} phút trước`;
      const changeTypeLabel = humanizeChangeType(change.changeType);
      const ariaLabel = `${changeTypeLabel}, ${deltaDisplay}, correlation score ${scoreDisplay}`;

      return {
        change,
        isStrong,
        scoreDisplay,
        deltaDisplay,
        changeTypeLabel,
        ariaLabel,
      };
    });
  });
}

function humanizeChangeType(type: string): string {
  switch (type) {
    case 'PROCESS_DEPLOYED':
      return 'Process deployment';
    case 'PROCESS_DEPLOY':
      return 'Process deployment';
    case 'WORKER_VERSION_CHANGED':
      return 'Worker version change';
    case 'CONFIG_CHANGED':
      return 'Config change';
    case 'TOPIC_CONFIG_CHANGED':
      return 'Topic config change';
    case 'SECRET_ROTATED':
      return 'Secret rotation';
    default:
      return type;
  }
}
