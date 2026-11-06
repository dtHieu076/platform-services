import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';

import { niceScale, projectX, projectY } from '../../utils/chart-scale.util';
import { formatBucketLabel } from '../../utils/metrics-formatter.util';
import { TranslatePipe } from '@ngx-translate/core';

export interface AreaChartPoint {
  readonly bucket: string;
  readonly value: number;
}

export interface AreaChartYFormat {
  readonly type: 'integer' | 'compact' | 'percent' | 'duration-ms';
  readonly decimals?: number;
}

@Component({
  selector: 'app-metrics-area-chart',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="area-chart">
      @if (title()) {
        <header class="area-chart__header">
          <h4 class="area-chart__title">
            @if (titleIsI18nKey()) { {{ title() | translate }} } @else { {{ title() }} }
          </h4>
        </header>
      }

      @if (!hasData()) {
        <div class="area-chart__empty">
          {{ 'service.metrics.chart.empty' | translate }}
        </div>
      } @else {
        <div class="area-chart__body" [style.height.px]="heightValue()">
          <svg class="area-chart__svg"
               [attr.viewBox]="'0 0 ' + viewBoxWidth + ' ' + heightValue()"
               preserveAspectRatio="none"
               role="img"
               [attr.aria-label]="title()"
               (mousemove)="onSvgMouseMove($event)"
               (mouseleave)="onSvgMouseLeave()">
            @for (t of yTicks(); track t.value) {
              <line class="grid-line"
                    [attr.x1]="paddingLeft"
                    [attr.x2]="viewBoxWidth - paddingRight"
                    [attr.y1]="t.y"
                    [attr.y2]="t.y"
                    [attr.stroke]="gridColor" />
            }

            @for (t of yTicks(); track t.value) {
              <text class="axis-label axis-label--y"
                    [attr.x]="paddingLeft - 8"
                    [attr.y]="t.y + 4"
                    text-anchor="end"
                    [attr.fill]="textColor">
                {{ t.label }}
              </text>
            }

            <path class="area-fill" [attr.d]="areaPath()" [attr.fill]="fillColor()" />

            <path class="area-line"
                  [attr.d]="linePath()"
                  fill="none"
                  [attr.stroke]="lineColor()"
                  stroke-width="2"
                  stroke-linejoin="round"
                  stroke-linecap="round" />

            @if (hoveredPoint(); as hp) {
              <line class="hover-line"
                    [attr.x1]="hp.x"
                    [attr.x2]="hp.x"
                    [attr.y1]="paddingTop"
                    [attr.y2]="heightValue() - paddingBottom"
                    [attr.stroke]="textColor"
                    stroke-dasharray="2 3"
                    opacity="0.5" />

              <circle class="hover-dot"
                      [attr.cx]="hp.x"
                      [attr.cy]="hp.y"
                      r="4"
                      [attr.fill]="lineColor()"
                      stroke="#fff"
                      stroke-width="2" />
            }

            @for (t of xTicks(); track t.index) {
              <text class="axis-label axis-label--x"
                    [attr.x]="t.x"
                    [attr.y]="heightValue() - paddingBottom + 18"
                    text-anchor="middle"
                    [attr.fill]="textColor">
                {{ t.label }}
              </text>
            }
          </svg>

          @if (hoveredPoint(); as hp) {
            <div class="chart-tooltip" [style.left.%]="(hp.x / viewBoxWidth) * 100">
              <div class="chart-tooltip__header">{{ hp.bucket }}</div>
              <div class="chart-tooltip__row">
                <span class="chart-tooltip__swatch" [style.background]="lineColor()"></span>
                <span class="chart-tooltip__value">{{ hp.value }}</span>
              </div>
            </div>
          }
        </div>
      }
    </section>
  `,
  styles: [`
    :host {
      --ink:           #15243b;
      --ink-strong:    #14284b;
      --muted:         #637083;
      --line:          #dce2e9;
      --line-soft:     #e9edf2;
      --surface:       #ffffff;
      --surface-soft:  #f8fafc;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      --easing:       cubic-bezier(0.16, 1, 0.3, 1);
      display: block;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .area-chart {
      display: flex;
      flex-direction: column;
      gap: 12px;
      padding: 20px 24px;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 16px;
    }

    .area-chart__header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      flex-wrap: wrap;
    }

    .area-chart__title {
      margin: 0;
      font-family: var(--font-sans);
      font-size: 15px;
      font-weight: 500;
      line-height: 1.4;
      color: var(--ink);
      text-transform: none;
      letter-spacing: 0;
    }

    .area-chart__empty {
      padding: 48px 20px;
      text-align: center;
      color: var(--muted);
      font-size: 12px;
      line-height: 1.7;
    }

    .area-chart__body {
      position: relative;
      width: 100%;
      min-height: 120px;
    }

    .area-chart__svg {
      display: block;
      width: 100%;
      height: 100%;
    }

    .grid-line { stroke-width: 1; opacity: 0.9; }

    .axis-label {
      font-family: var(--font-sans);
      font-size: 10px;
      font-variant-numeric: tabular-nums;
      user-select: none;
    }

    .area-fill, .area-line, .hover-dot { pointer-events: none; }

    .chart-tooltip {
      position: absolute;
      top: 8px;
      transform: translateX(-50%);
      z-index: 10;
      min-width: 100px;
      padding: 8px 10px;
      background: var(--ink-strong);
      color: #ffffff;
      border-radius: 7px;
      box-shadow: 0 8px 24px rgba(21, 36, 59, 0.18);
      pointer-events: none;
      font-family: var(--font-sans);
      font-size: 11px;
      line-height: 1.5;
      animation: tooltip-in 100ms var(--easing);
    }

    @keyframes tooltip-in {
      from { opacity: 0; transform: translate(-50%, -4px); }
      to   { opacity: 1; transform: translate(-50%, 0); }
    }

    .chart-tooltip__header {
      font-weight: 500;
      font-size: 10px;
      color: rgba(255, 255, 255, 0.65);
      margin-bottom: 4px;
      font-variant-numeric: tabular-nums;
    }

    .chart-tooltip__row { display: flex; align-items: center; gap: 6px; }

    .chart-tooltip__swatch {
      width: 8px;
      height: 8px;
      border-radius: 2px;
      flex-shrink: 0;
    }

    .chart-tooltip__value {
      font-weight: 500;
      font-variant-numeric: tabular-nums;
    }
  `],
})
export class MetricsAreaChartComponent {
  readonly title = input<string>('');
  readonly titleIsI18nKey = input<boolean>(true);
  readonly data = input.required<readonly AreaChartPoint[]>();
  readonly granularity = input<'hour' | 'day' | 'week' | 'month'>('day');
  readonly height = input<number>(200);
  readonly yFormat = input<AreaChartYFormat>({ type: 'compact' });
  readonly lineColor = input<string>('#14284b');
  readonly fillColor = input<string>('rgba(20, 40, 75, 0.08)');
  readonly yTickCount = input<number>(4);

  readonly pointClick = output<AreaChartPoint>();

  protected readonly viewBoxWidth = 800;
  protected readonly paddingLeft = 56;
  protected readonly paddingRight = 16;
  protected readonly paddingTop = 12;
  protected readonly paddingBottom = 32;
  protected readonly gridColor = '#e9edf2';
  protected readonly textColor = '#637083';

  protected readonly hoveredIndex = signal<number | null>(null);
  protected readonly hasData = computed(() => this.data().length > 0);
  protected readonly heightValue = computed(() => Math.max(120, this.height()));

  protected readonly yScale = computed(() => {
    let max = 0;
    for (const p of this.data()) {
      if (Number.isFinite(p.value) && p.value > max) max = p.value;
    }
    if (max <= 0) max = 1;
    return niceScale(0, max, this.yTickCount());
  });

  protected readonly yTicks = computed(() =>
    this.yScale().ticks.map((t) => ({
      value: t,
      y: this.projectYValue(t),
      label: this.formatYValue(t),
    })),
  );

  protected readonly points = computed(() =>
    this.data().map((p, i) => ({
      x: this.projectXIndex(i),
      y: this.projectYValue(p.value),
      bucket: p.bucket,
      value: p.value,
    })),
  );

  protected readonly linePath = computed(() => {
    const pts = this.points();
    if (pts.length === 0) return '';
    return pts.map((p, i) => `${i === 0 ? 'M' : 'L'}${p.x.toFixed(2)},${p.y.toFixed(2)}`).join(' ');
  });

  protected readonly areaPath = computed(() => {
    const pts = this.points();
    if (pts.length === 0) return '';
    const baselineY = this.heightValue() - this.paddingBottom;
    const first = pts[0];
    const last = pts[pts.length - 1];
    const top = pts.map((p, i) => `${i === 0 ? 'M' : 'L'}${p.x.toFixed(2)},${p.y.toFixed(2)}`).join(' ');
    return `${top} L${last.x.toFixed(2)},${baselineY.toFixed(2)} L${first.x.toFixed(2)},${baselineY.toFixed(2)} Z`;
  });

  protected readonly xTicks = computed(() => {
    const pts = this.points();
    const n = pts.length;
    if (n === 0) return [];
    const maxLabels = 8;
    const step = Math.max(1, Math.ceil(n / maxLabels));
    const labels = [];
    for (let i = 0; i < n; i += step) {
      labels.push({
        index: i,
        x: pts[i].x,
        label: formatBucketLabel(pts[i].bucket, pts[i].bucket, this.granularity()),
      });
    }
    if (labels.length > 0 && labels[labels.length - 1].index !== n - 1) {
      labels.push({
        index: n - 1,
        x: pts[n - 1].x,
        label: formatBucketLabel(pts[n - 1].bucket, pts[n - 1].bucket, this.granularity()),
      });
    }
    return labels;
  });

  protected readonly hoveredPoint = computed(() => {
    const idx = this.hoveredIndex();
    if (idx === null) return null;
    return this.points()[idx] ?? null;
  });

  protected onSvgMouseMove(event: MouseEvent): void {
    const svg = event.currentTarget as SVGSVGElement | null;
    if (!svg) return;
    const rect = svg.getBoundingClientRect();
    if (rect.width <= 0) return;
    const relativeX = ((event.clientX - rect.left) / rect.width) * this.viewBoxWidth;
    const usableWidth = this.viewBoxWidth - this.paddingLeft - this.paddingRight;
    const n = this.points().length;
    if (n === 0) { this.hoveredIndex.set(null); return; }
    if (n === 1) { this.hoveredIndex.set(0); return; }
    const ratio = Math.max(0, Math.min(1, (relativeX - this.paddingLeft) / usableWidth));
    this.hoveredIndex.set(Math.round(ratio * (n - 1)));
  }

  protected onSvgMouseLeave(): void { this.hoveredIndex.set(null); }

  protected onPointClick(): void {
    const p = this.hoveredPoint();
    if (p) this.pointClick.emit({ bucket: p.bucket, value: p.value });
  }

  private projectYValue(value: number): number {
    return projectY(value, this.yScale(), this.heightValue(), this.paddingTop, this.paddingBottom);
  }

  private projectXIndex(index: number): number {
    return projectX(index, this.points().length, this.viewBoxWidth, this.paddingLeft, this.paddingRight);
  }

  private formatYValue(value: number): string {
    const fmt = this.yFormat();
    const decimals = fmt.decimals ?? 0;
    switch (fmt.type) {
      case 'integer': return new Intl.NumberFormat('vi-VN').format(Math.round(value));
      case 'compact': return this.compactNumber(value);
      case 'percent': return `${(value * 100).toFixed(decimals)}%`;
      case 'duration-ms':
        if (value >= 1000) return `${(value / 1000).toFixed(1)}s`;
        return `${Math.round(value)}ms`;
    }
  }

  private compactNumber(value: number): string {
    const abs = Math.abs(value);
    if (abs < 1000) return String(Math.round(value));
    if (abs < 1_000_000) return `${(value / 1000).toFixed(abs < 10_000 ? 1 : 0)}k`;
    if (abs < 1_000_000_000) return `${(value / 1_000_000).toFixed(1)}M`;
    return `${(value / 1_000_000_000).toFixed(2)}B`;
  }
}