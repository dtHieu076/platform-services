import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import type { LlmUsagePoint } from '../../models';
import { SlicePipe } from '@angular/common';

const W = 400;
const H = 120;
const PAD = 4;

@Component({
  selector: 'app-llm-usage-chart',
  standalone: true,
  imports: [TranslatePipe, SlicePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="chart">
      <header class="chart__head">
        <h3 class="chart__title">{{ 'selfhealing.analytics.charts.llmUsage' | translate }}</h3>
        <span class="total mono">{{ totalCalls() }} calls</span>
      </header>

      @if (aggregated().length === 0) {
        <p class="empty">{{ 'selfhealing.analytics.charts.empty' | translate }}</p>
      } @else {
        <svg viewBox="0 0 400 120" preserveAspectRatio="none" class="chart__svg">
          @for (bar of bars(); track bar.ts) {
            <rect [attr.x]="bar.x" [attr.y]="bar.y" [attr.width]="bar.w" [attr.height]="bar.h" fill="#4f46e5" rx="1" />
          }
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
      }
      .chart__title {
        margin: 0;
        font-size: var(--text-md);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .total {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        color: var(--color-gray-500);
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
export class LlmUsageChartComponent {
  readonly points = input<readonly LlmUsagePoint[]>([]);

  protected readonly aggregated = computed(() => {
    const map = new Map<string, number>();
    for (const p of this.points()) {
      map.set(p.timestamp, (map.get(p.timestamp) ?? 0) + p.callCount);
    }
    return Array.from(map.entries())
      .sort(([a], [b]) => a.localeCompare(b))
      .map(([ts, count]) => ({ ts, count }));
  });

  protected readonly totalCalls = computed(() => this.aggregated().reduce((sum, p) => sum + p.count, 0));

  protected readonly bars = computed(() => {
    const data = this.aggregated();
    if (data.length === 0) return [];
    const max = Math.max(1, ...data.map((d) => d.count));
    const step = (W - 2 * PAD) / data.length;
    const bw = Math.max(2, step * 0.7);
    return data.map((d, i) => {
      const h = (d.count / max) * (H - 2 * PAD);
      return {
        ts: d.ts,
        x: PAD + i * step + (step - bw) / 2,
        y: H - PAD - h,
        w: bw,
        h,
      };
    });
  });

  protected readonly minTimestamp = computed(() => this.aggregated()[0]?.ts ?? '');
  protected readonly maxTimestamp = computed(() => this.aggregated()[this.aggregated().length - 1]?.ts ?? '');
}
