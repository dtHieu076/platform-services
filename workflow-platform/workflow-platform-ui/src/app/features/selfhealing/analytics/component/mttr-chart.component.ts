import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import type { MttrPoint } from '../../models';
import { SlicePipe } from '@angular/common';

const W = 400;
const H = 120;
const PAD = 8;

@Component({
  selector: 'app-mttr-chart',
  standalone: true,
  imports: [TranslatePipe, SlicePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="chart">
      <header class="chart__head">
        <h3 class="chart__title">{{ 'selfhealing.analytics.charts.mttrTrend' | translate }}</h3>
        <div class="legend">
          <span class="legend__item">
            <span class="dot dot--p50"></span>
            P50
          </span>
          <span class="legend__item">
            <span class="dot dot--p95"></span>
            P95
          </span>
        </div>
      </header>

      @if (points().length === 0) {
        <p class="empty">{{ 'selfhealing.analytics.charts.empty' | translate }}</p>
      } @else {
        <svg viewBox="0 0 400 120" preserveAspectRatio="none" class="chart__svg">
          <polyline
            [attr.points]="p50Path()"
            fill="none"
            stroke="#4f46e5"
            stroke-width="2"
            vector-effect="non-scaling-stroke" />
          <polyline
            [attr.points]="p95Path()"
            fill="none"
            stroke="#b91c1c"
            stroke-width="2"
            vector-effect="non-scaling-stroke"
            stroke-dasharray="4 3" />
        </svg>
        <div class="chart__foot">
          <span class="mono">{{ minTimestamp() | slice: 0 : 10 }}</span>
          <span class="mono">{{ maxTimestamp() | slice: 0 : 10 }}</span>
        </div>
      }
    </div>
  `,
  styles: [
    `
      .chart {
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-xl);
        box-shadow: var(--shadow-sm);
        padding: var(--space-5) var(--space-6);
        display: flex;
        flex-direction: column;
        gap: var(--space-4);
        min-width: 0;
      }
      .chart__head {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: var(--space-3);
        flex-wrap: wrap;
      }
      .chart__title {
        margin: 0;
        font-size: var(--text-md);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .legend {
        display: flex;
        gap: var(--space-3);
      }
      .legend__item {
        display: inline-flex;
        align-items: center;
        gap: 4px;
        font-size: var(--text-xs);
        color: var(--color-gray-600);
      }
      .dot {
        width: 8px;
        height: 8px;
        border-radius: 50%;
      }
      .dot--p50 {
        background: #4f46e5;
      }
      .dot--p95 {
        background: #b91c1c;
      }
      .chart__svg {
        width: 100%;
        height: 160px;
      }
      .chart__foot {
        display: flex;
        justify-content: space-between;
        font-size: var(--text-2xs);
        color: var(--color-gray-500);
      }
      .mono {
        font-family: var(--font-mono);
      }
      .empty {
        margin: 0;
        padding: 40px var(--space-4);
        text-align: center;
        color: var(--color-gray-500);
        font-size: var(--text-sm);
      }
    `,
  ],
})
export class MttrChartComponent {
  readonly points = input<readonly MttrPoint[]>([]);

  protected readonly maxValue = computed(() => {
    const pts = this.points();
    if (pts.length === 0) return 1;
    return Math.max(1, ...pts.map((p) => Math.max(p.p50Seconds, p.p95Seconds)));
  });

  protected readonly p50Path = computed(() => this.buildPath(this.points().map((p) => p.p50Seconds)));
  protected readonly p95Path = computed(() => this.buildPath(this.points().map((p) => p.p95Seconds)));

  protected readonly minTimestamp = computed(() => this.points()[0]?.timestamp ?? '');
  protected readonly maxTimestamp = computed(() => this.points()[this.points().length - 1]?.timestamp ?? '');

  private buildPath(values: readonly number[]): string {
    if (values.length === 0) return '';
    if (values.length === 1) {
      const y = this.y(values[0]);
      return `0,${y} ${W},${y}`;
    }
    const step = (W - 2 * PAD) / (values.length - 1);
    return values.map((v, i) => `${PAD + i * step},${this.y(v)}`).join(' ');
  }

  private y(value: number): number {
    const max = this.maxValue();
    const usable = H - 2 * PAD;
    return H - PAD - (Math.min(value, max) / max) * usable;
  }
}
