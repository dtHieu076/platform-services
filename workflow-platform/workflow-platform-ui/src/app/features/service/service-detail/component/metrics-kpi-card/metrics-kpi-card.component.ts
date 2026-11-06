import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { CommonModule } from '@angular/common';

import {
  DeltaDisplay,
  formatCompactNumber,
  formatDelta,
  formatDurationMs,
  formatInteger,
  formatPercent,
} from '../../utils/metrics-formatter.util';
import { MiniSparklineComponent } from '../service-live-monitor/mini-sparkline/mini-sparkline.component';
import { TranslatePipe } from '@ngx-translate/core';

export type KpiValueFormat = 'integer' | 'compact' | 'percent' | 'duration-ms' | 'plain';

@Component({
  selector: 'app-metrics-kpi-card',
  standalone: true,
  imports: [CommonModule, TranslatePipe, MiniSparklineComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="kpi-card" [class]="'kpi-card--' + tone()">
      <div class="kpi-card__head">
        <div class="kpi-card__label-row">
          @if (iconPath(); as path) {
            <svg class="kpi-card__icon" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                 stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path [attr.d]="path" />
            </svg>
          }
          <span class="kpi-card__label">
            @if (labelIsI18nKey()) { {{ label() | translate }} } @else { {{ label() }} }
          </span>
        </div>

        @if (hasDelta()) {
          <span class="kpi-card__delta" [class]="deltaClass()" [title]="'service.metrics.compare.tooltip' | translate">
            <span class="kpi-card__delta-dot" aria-hidden="true"></span>
            <span>{{ delta().text }}</span>
          </span>
        }
      </div>

      <div class="kpi-card__value">{{ displayValue() }}</div>

      @if (subtitle(); as sub) {
        <div class="kpi-card__subtitle">{{ sub }}</div>
      }

      @if (hasSparkline()) {
        <div class="kpi-card__sparkline" aria-hidden="true">
          <app-mini-sparkline [data]="sparkline()" [color]="sparklineColor()" [width]="120" [height]="28" />
        </div>
      }
    </div>
  `,
  styles: [`
    :host {
      --ink:           #15243b;
      --ink-strong:    #14284b;
      --muted:         #637083;
      --accent-ink:    #b6430e;
      --line:          #dce2e9;
      --line-soft:     #e9edf2;
      --surface:       #ffffff;
      --surface-soft:  #f8fafc;
      --success:       #047857;
      --danger:        #b91c1c;
      --warning:       #92400e;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      --easing:       cubic-bezier(0.16, 1, 0.3, 1);
      display: block;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .kpi-card {
      display: flex;
      flex-direction: column;
      gap: 10px;
      padding: 16px 18px;
      min-height: 108px;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 12px;
      position: relative;
      overflow: hidden;
      transition: border-color 150ms var(--easing);
    }

    .kpi-card:hover { border-color: #a8b4c4; }

    /* Tone accent bar — 2px left border */
    .kpi-card::before {
      content: '';
      position: absolute;
      top: 0;
      left: 0;
      bottom: 0;
      width: 2px;
      background: var(--line);
    }

    .kpi-card--primary::before { background: var(--ink-strong); }
    .kpi-card--success::before { background: var(--success); }
    .kpi-card--danger::before  { background: var(--danger); }
    .kpi-card--warning::before { background: var(--warning); }

    .kpi-card__head {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
    }

    .kpi-card__label-row {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      min-width: 0;
    }

    .kpi-card__icon {
      width: 14px;
      height: 14px;
      flex-shrink: 0;
      color: var(--muted);
    }

    .kpi-card__label {
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      text-transform: none;
      letter-spacing: 0;
      color: var(--muted);
      line-height: 1.7;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    /* Delta — dot + text, no bg */
    .kpi-card__delta {
      display: inline-flex;
      align-items: center;
      gap: 5px;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      font-variant-numeric: tabular-nums;
      white-space: nowrap;
      flex-shrink: 0;
    }

    .kpi-card__delta-dot {
      width: 5px;
      height: 5px;
      border-radius: 50%;
      background: currentColor;
      flex-shrink: 0;
    }

    .kpi-card__delta--good    { color: var(--success); }
    .kpi-card__delta--bad     { color: var(--danger); }
    .kpi-card__delta--unknown { color: var(--muted); }

    .kpi-card__value {
      font-family: var(--font-sans);
      font-size: 24px;
      font-weight: 500;
      line-height: 1.1;
      letter-spacing: -0.02em;
      color: var(--ink);
      font-variant-numeric: tabular-nums;
      word-break: break-word;
    }

    .kpi-card--primary .kpi-card__value { color: var(--ink-strong); }
    .kpi-card--success .kpi-card__value { color: var(--success); }
    .kpi-card--danger  .kpi-card__value { color: var(--danger); }
    .kpi-card--warning .kpi-card__value { color: var(--warning); }

    .kpi-card__subtitle {
      font-size: 11px;
      line-height: 1.7;
      color: var(--muted);
    }

    .kpi-card__sparkline {
      margin-top: auto;
      height: 28px;
      display: flex;
      align-items: flex-end;
    }
    .kpi-card__sparkline app-mini-sparkline {
      width: 100%;
      height: 100%;
    }
  `],
})
export class MetricsKpiCardComponent {
  readonly label = input.required<string>();
  readonly labelIsI18nKey = input<boolean>(true);
  readonly value = input<number | null>(null);
  readonly format = input<KpiValueFormat>('integer');
  readonly emptyText = input<string>('—');
  readonly sparkline = input<readonly number[]>([]);
  readonly sparklineColor = input<string>('#14284b');
  readonly deltaPct = input<number | null>(null);
  readonly lowerIsBetter = input<boolean>(false);
  readonly tone = input<'neutral' | 'success' | 'danger' | 'warning' | 'primary'>('neutral');
  readonly iconPath = input<string | null>(null);
  readonly subtitle = input<string | null>(null);

  protected readonly displayValue = computed<string>(() => {
    const v = this.value();
    if (v === null || v === undefined || !Number.isFinite(v)) return this.emptyText();
    switch (this.format()) {
      case 'integer': return formatInteger(v);
      case 'compact': return formatCompactNumber(v);
      case 'percent': return formatPercent(v);
      case 'duration-ms': return formatDurationMs(v);
      case 'plain': return String(v);
    }
  });

  protected readonly delta = computed<DeltaDisplay>(() =>
    formatDelta(this.deltaPct(), this.lowerIsBetter()),
  );

  protected readonly hasSparkline = computed(() => this.sparkline().length > 1);
  protected readonly hasDelta = computed(() => this.delta().direction !== 'unknown');

  protected readonly deltaClass = computed(() => {
    const d = this.delta();
    if (d.direction === 'unknown') return 'kpi-card__delta--unknown';
    return d.positive ? 'kpi-card__delta--good' : 'kpi-card__delta--bad';
  });
}