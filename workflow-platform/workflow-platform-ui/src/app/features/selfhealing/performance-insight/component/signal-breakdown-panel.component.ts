import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import type { SignalBreakdown, SignalValue } from '../../models';
import { signalLabelKey } from '../../mappers/performance-insight.mapper';

const MAX_BAR_Z = 4.0;

@Component({
  selector: 'app-signal-breakdown-panel',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <h2 class="panel__title">{{ 'selfhealing.performance.section.signalBreakdown' | translate }}</h2>
        <span class="panel__meta">
          {{ breakdown().anomalyCount }}/{{ breakdown().signals.length }}
          {{ 'selfhealing.performance.signalsAnomalous' | translate }}
        </span>
      </header>

      <div class="panel__body">
        @if (breakdown().signals.length === 0) {
          <p class="empty-note">{{ 'selfhealing.performance.noSignalData' | translate }}</p>
        } @else {
          <ul class="signal-list">
            @for (row of rows(); track row.signal.signal) {
              <li class="signal-row" [class.signal-row--anomalous]="row.signal.isAnomalous">
                <div class="signal-row__head">
                  <span class="signal-row__label">{{ row.labelKey | translate }}</span>
                  <span class="signal-row__z" [class.signal-row__z--bad]="row.signal.isAnomalous">
                    z={{ row.zDisplay }}
                  </span>
                </div>

                <div class="signal-row__bar" role="img" [attr.aria-label]="row.ariaLabel">
                  <span
                    class="signal-row__bar-fill"
                    [class.signal-row__bar-fill--bad]="row.signal.isAnomalous"
                    [style.width.%]="row.barWidth"></span>
                </div>

                <div class="signal-row__values">
                  <span class="signal-row__current">
                    {{ 'selfhealing.performance.current' | translate }}:
                    <strong>{{ row.currentFormatted }}</strong>
                  </span>
                  <span class="signal-row__direction">
                    {{ row.directionSymbol }} {{ row.directionLabelKey | translate }}
                  </span>
                </div>
              </li>
            }
          </ul>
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

      .signal-list {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
      }
      .signal-row {
        display: flex;
        flex-direction: column;
        gap: 6px;
        padding: var(--space-3) var(--space-4);
        border-radius: var(--radius-md);
        background: var(--surface-soft);
      }
      .signal-row--anomalous {
        background: #fef3c7;
      }

      .signal-row__head {
        display: flex;
        justify-content: space-between;
        align-items: baseline;
        gap: var(--space-3);
      }
      .signal-row__label {
        font-size: var(--text-sm);
        font-weight: 600;
        color: var(--ink);
      }
      .signal-row__z {
        font-family: var(--font-sans);
        font-size: var(--text-xs);
        font-variant-numeric: tabular-nums;
        color: var(--muted);
        font-weight: 500;
      }
      .signal-row__z--bad {
        color: var(--danger);
        font-weight: 600;
      }

      .signal-row__bar {
        width: 100%;
        height: 8px;
        background: var(--line);
        border-radius: 999px;
        overflow: hidden;
      }
      .signal-row__bar-fill {
        display: block;
        height: 100%;
        background: var(--muted);
        border-radius: inherit;
        transition: width 200ms var(--easing-standard);
      }
      .signal-row__bar-fill--bad {
        background: var(--danger);
      }

      .signal-row__values {
        display: flex;
        justify-content: space-between;
        align-items: baseline;
        gap: var(--space-3);
        font-size: var(--text-xs);
        color: var(--muted);
      }
      .signal-row__current strong {
        color: var(--ink);
        font-weight: 600;
        font-variant-numeric: tabular-nums;
      }
      .signal-row__direction {
        font-variant-numeric: tabular-nums;
        font-weight: 500;
        white-space: nowrap;
      }
    `,
  ],
})
export class SignalBreakdownPanelComponent {
  readonly breakdown = input.required<SignalBreakdown>();

  protected readonly rows = computed(() => {
    return this.breakdown().signals.map((signal) => {
      const absZ = Math.abs(signal.zScore);
      const barWidth = Math.min(100, Math.round((absZ / MAX_BAR_Z) * 100));
      const zDisplay = signal.zScore >= 0 ? `+${signal.zScore.toFixed(2)}` : `−${Math.abs(signal.zScore).toFixed(2)}`;
      const directionSymbol = signal.badWhenHigher ? '↑' : '↓';
      const directionLabelKey = signal.badWhenHigher
        ? 'selfhealing.performance.direction.badWhenHigher'
        : 'selfhealing.performance.direction.badWhenLower';

      return {
        signal,
        labelKey: signalLabelKey(signal.signal),
        zDisplay,
        barWidth,
        currentFormatted: formatSignalValue(signal),
        directionSymbol,
        directionLabelKey,
        ariaLabel: `${signalLabelKey(signal.signal)} z=${zDisplay}`,
      };
    });
  });
}

function formatSignalValue(signal: SignalValue): string {
  if (signal.signal === 'THROUGHPUT') {
    return `${Math.round(signal.current)} jobs`;
  }
  if (signal.signal === 'RETRY_RATE') {
    return `${(signal.current * 100).toFixed(1)}%`;
  }
  return `${Math.round(signal.current)} ms`;
}
