import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import type { AutoFixRatePoint } from '../../models';
import { SlicePipe } from '@angular/common';

const W = 400;
const H = 120;
const PAD = 8;

@Component({
  selector: 'app-auto-fix-rate-chart',
  standalone: true,
  imports: [TranslatePipe, SlicePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="chart">
      <header class="chart__head">
        <h3 class="chart__title">{{ 'selfhealing.analytics.charts.autoFixRate' | translate }}</h3>
      </header>

      @if (points().length === 0) {
        <p class="empty">{{ 'selfhealing.analytics.charts.empty' | translate }}</p>
      } @else {
        <svg viewBox="0 0 400 120" preserveAspectRatio="none" class="chart__svg">
          <polygon [attr.points]="areaPath()" fill="#4f46e5" fill-opacity="0.15" />
          <polyline
            [attr.points]="linePath()"
            fill="none"
            stroke="#4f46e5"
            stroke-width="2"
            vector-effect="non-scaling-stroke" />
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
      }
      .chart__title {
        margin: 0;
        font-size: var(--text-md);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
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
export class AutoFixRateChartComponent {
  readonly points = input<readonly AutoFixRatePoint[]>([]);

  protected readonly linePath = computed(() => this.buildLine(this.points().map((p) => p.rate)));
  protected readonly areaPath = computed(() => this.buildArea(this.points().map((p) => p.rate)));

  protected readonly minTimestamp = computed(() => this.points()[0]?.timestamp ?? '');
  protected readonly maxTimestamp = computed(() => this.points()[this.points().length - 1]?.timestamp ?? '');

  private buildLine(values: readonly number[]): string {
    if (values.length === 0) return '';
    if (values.length === 1) {
      const y = this.y(values[0]);
      return `0,${y} ${W},${y}`;
    }
    const step = (W - 2 * PAD) / (values.length - 1);
    return values.map((v, i) => `${PAD + i * step},${this.y(v)}`).join(' ');
  }

  private buildArea(values: readonly number[]): string {
    const line = this.buildLine(values);
    if (!line) return '';
    return `0,${H - PAD} ${line} ${W},${H - PAD}`;
  }

  private y(rate: number): number {
    const clamped = Math.max(0, Math.min(1, rate));
    return H - PAD - clamped * (H - 2 * PAD);
  }
}
