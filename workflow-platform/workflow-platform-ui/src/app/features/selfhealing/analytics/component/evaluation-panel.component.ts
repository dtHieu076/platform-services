import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { EvaluationReport } from '../../models/performance-insight.model';

@Component({
  selector: 'app-evaluation-panel',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (!report() || report()!.production.sampleCount === 0) {
      <div class="empty-state">
        <div class="empty-icon" aria-hidden="true">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <path d="M3 3v18h18M7 14l4-4 3 3 5-5" />
          </svg>
        </div>
        <h3>{{ 'selfhealing.performance.evaluation.empty.title' | translate }}</h3>
        <p>{{ 'selfhealing.performance.evaluation.empty.message' | translate }}</p>
      </div>
    } @else {
      <div class="metric-grid">
        <div class="metric-card">
          <div class="metric-card__label">{{ 'selfhealing.performance.evaluation.precision' | translate }}</div>
          <div class="metric-card__value">{{ pct(report()!.production.precision) }}</div>
          <div class="metric-card__baseline">
            {{ 'selfhealing.performance.evaluation.baseline' | translate }}:
            <span>{{ pct(report()!.singleMetricBaseline.precision) }}</span>
          </div>
        </div>
        <div class="metric-card">
          <div class="metric-card__label">{{ 'selfhealing.performance.evaluation.recall' | translate }}</div>
          <div class="metric-card__value">{{ pct(report()!.production.recall) }}</div>
          <div class="metric-card__baseline">
            {{ 'selfhealing.performance.evaluation.baseline' | translate }}:
            <span>{{ pct(report()!.singleMetricBaseline.recall) }}</span>
          </div>
        </div>
        <div class="metric-card">
          <div class="metric-card__label">
            {{ 'selfhealing.performance.evaluation.diagnosisAccuracy' | translate }}
          </div>
          <div class="metric-card__value">{{ pct(report()!.production.diagnosisAccuracy) }}</div>
          <div class="metric-card__baseline">&nbsp;</div>
        </div>
        <div class="metric-card">
          <div class="metric-card__label">
            {{ 'selfhealing.performance.evaluation.silenceCorrectness' | translate }}
          </div>
          <div class="metric-card__value">{{ pct(report()!.production.silenceCorrectness) }}</div>
          <div class="metric-card__baseline">&nbsp;</div>
        </div>
        <div class="metric-card">
          <div class="metric-card__label">
            {{ 'selfhealing.performance.evaluation.leadTime' | translate }}
          </div>
          <div class="metric-card__value">{{ report()!.production.leadTimeMinutes.toFixed(1) }} min</div>
          <div class="metric-card__baseline">
            {{ 'selfhealing.performance.evaluation.baseline' | translate }}:
            <span>{{ report()!.flatCorrelationBaseline.leadTimeMinutes.toFixed(1) }} min</span>
          </div>
        </div>
        <div class="metric-card">
          <div class="metric-card__label">
            {{ 'selfhealing.performance.evaluation.falsePositiveRate' | translate }}
          </div>
          <div class="metric-card__value">{{ pct(report()!.production.falsePositiveRate) }}</div>
          <div class="metric-card__baseline">
            {{ 'selfhealing.performance.evaluation.baseline' | translate }}:
            <span>{{ pct(report()!.singleMetricBaseline.falsePositiveRate) }}</span>
          </div>
        </div>
      </div>

      <section class="panel">
        <header class="panel__header">
          <h3 class="panel__title">
            {{ 'selfhealing.performance.evaluation.comparisonTitle' | translate }}
          </h3>
        </header>
        <div class="panel__body">
          <div class="comparison-row">
            <span class="comparison-row__label">
              {{ 'selfhealing.performance.evaluation.precision' | translate }}
            </span>
            <div class="comparison-row__bars">
              <div class="compare-bar">
                <span class="compare-bar__name">{{ 'selfhealing.performance.evaluation.production' | translate }}</span>
                <div class="compare-bar__track">
                  <span
                    class="compare-bar__fill compare-bar__fill--primary"
                    [style.width.%]="barWidth(report()!.production.precision)"></span>
                </div>
                <span class="compare-bar__value">{{ pct(report()!.production.precision) }}</span>
              </div>
              <div class="compare-bar">
                <span class="compare-bar__name">
                  {{ 'selfhealing.performance.evaluation.singleMetric' | translate }}
                </span>
                <div class="compare-bar__track">
                  <span
                    class="compare-bar__fill"
                    [style.width.%]="barWidth(report()!.singleMetricBaseline.precision)"></span>
                </div>
                <span class="compare-bar__value">{{ pct(report()!.singleMetricBaseline.precision) }}</span>
              </div>
            </div>
          </div>

          <div class="comparison-row">
            <span class="comparison-row__label">
              {{ 'selfhealing.performance.evaluation.leadTime' | translate }}
            </span>
            <div class="comparison-row__bars">
              <div class="compare-bar">
                <span class="compare-bar__name">{{ 'selfhealing.performance.evaluation.production' | translate }}</span>
                <div class="compare-bar__track">
                  <span
                    class="compare-bar__fill compare-bar__fill--primary"
                    [style.width.%]="leadBarWidth(report()!.production.leadTimeMinutes)"></span>
                </div>
                <span class="compare-bar__value">{{ report()!.production.leadTimeMinutes.toFixed(1) }}m</span>
              </div>
              <div class="compare-bar">
                <span class="compare-bar__name">
                  {{ 'selfhealing.performance.evaluation.flatCorrelation' | translate }}
                </span>
                <div class="compare-bar__track">
                  <span
                    class="compare-bar__fill"
                    [style.width.%]="leadBarWidth(report()!.flatCorrelationBaseline.leadTimeMinutes)"></span>
                </div>
                <span class="compare-bar__value">
                  {{ report()!.flatCorrelationBaseline.leadTimeMinutes.toFixed(1) }}m
                </span>
              </div>
            </div>
          </div>

          <p class="sample-note">
            {{ 'selfhealing.performance.evaluation.sampleCount' | translate }}:
            <strong>{{ report()!.production.sampleCount }}</strong>
          </p>
        </div>
      </section>
    }
  `,
  styles: [
    `
      :host {
        display: block;
      }

      /* ── Empty state ──────────────────────────────── */
      .empty-state {
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: 14px;
        padding: 80px var(--space-8);
        text-align: center;
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: var(--radius-xl);
      }
      .empty-state h3 {
        margin: 0;
        font-family: var(--font-display);
        font-size: var(--text-xl);
        font-weight: 500;
        color: var(--ink);
      }
      .empty-state p {
        margin: 0;
        max-width: 480px;
        font-size: var(--text-sm);
        color: var(--muted);
      }
      .empty-icon {
        display: grid;
        place-items: center;
        width: 56px;
        height: 56px;
        border-radius: var(--radius-lg);
        background: var(--surface-hover);
        color: var(--muted);
      }
      .empty-icon svg {
        width: 26px;
        height: 26px;
      }

      /* ── Metric grid ──────────────────────────────── */
      .metric-grid {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
        gap: var(--space-5);
      }
      .metric-card {
        display: flex;
        flex-direction: column;
        gap: 6px;
        padding: var(--space-6);
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: var(--radius-xl);
      }
      .metric-card__label {
        font-size: var(--text-xs);
        font-weight: 500;
        color: var(--muted);
      }
      .metric-card__value {
        font-size: 24px;
        font-weight: 600;
        color: var(--ink);
        font-variant-numeric: tabular-nums;
      }
      .metric-card__baseline {
        font-size: var(--text-xs);
        color: var(--muted);
      }
      .metric-card__baseline span {
        color: var(--ink);
        font-weight: 500;
        font-variant-numeric: tabular-nums;
      }

      /* ── Panel ────────────────────────────────────── */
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
        margin: 0;
        font-family: var(--font-display);
        font-size: var(--text-lg);
        font-weight: 500;
        color: var(--ink);
      }
      .panel__body {
        padding: var(--space-6) var(--space-7);
        display: flex;
        flex-direction: column;
        gap: var(--space-6);
      }

      /* ── Comparison rows ──────────────────────────── */
      .comparison-row {
        display: flex;
        flex-direction: column;
        gap: var(--space-3);
      }
      .comparison-row__label {
        font-size: var(--text-sm);
        font-weight: 600;
        color: var(--ink);
      }
      .comparison-row__bars {
        display: flex;
        flex-direction: column;
        gap: var(--space-3);
      }

      .compare-bar {
        display: grid;
        grid-template-columns: 130px 1fr 60px;
        gap: var(--space-4);
        align-items: center;
      }
      .compare-bar__name {
        font-size: var(--text-xs);
        color: var(--muted);
        font-weight: 500;
      }
      .compare-bar__track {
        width: 100%;
        height: 10px;
        background: var(--line-soft);
        border-radius: 999px;
        overflow: hidden;
      }
      .compare-bar__fill {
        display: block;
        height: 100%;
        background: var(--muted);
        border-radius: inherit;
        transition: width 300ms var(--easing-standard);
      }
      .compare-bar__fill--primary {
        background: var(--ink-strong);
      }
      .compare-bar__value {
        text-align: right;
        font-size: var(--text-xs);
        color: var(--ink);
        font-weight: 600;
        font-variant-numeric: tabular-nums;
      }

      /* ── Sample note ──────────────────────────────── */
      .sample-note {
        margin: 0;
        font-size: var(--text-xs);
        color: var(--muted);
        text-align: right;
      }
      .sample-note strong {
        color: var(--ink);
        font-variant-numeric: tabular-nums;
      }
    `,
  ],
})
export class EvaluationPanelComponent {
  readonly report = input<EvaluationReport | null>(null);

  protected pct(v: number): string {
    return `${(v * 100).toFixed(1)}%`;
  }

  protected barWidth(v: number): number {
    return Math.max(0, Math.min(100, v * 100));
  }

  protected leadBarWidth(minutes: number): number {
    // Scale relative to 30 minutes maximum
    return Math.max(0, Math.min(100, (minutes / 30) * 100));
  }
}
