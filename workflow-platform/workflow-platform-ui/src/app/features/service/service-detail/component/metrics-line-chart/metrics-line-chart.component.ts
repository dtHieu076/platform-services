import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';

import { niceScale, projectX, projectY } from '../../utils/chart-scale.util';
import { formatBucketLabel } from '../../utils/metrics-formatter.util';
import { TranslatePipe } from '@ngx-translate/core';

export interface LineChartSeries {
  readonly key: string;
  readonly label: string;
  readonly color: string;
  readonly dashed?: boolean;
  readonly data: readonly LineChartPoint[];
}

export interface LineChartPoint {
  readonly bucket: string;
  readonly value: number;
}

export interface LineChartYFormat {
  readonly type: 'integer' | 'compact' | 'percent' | 'duration-ms';
  readonly decimals?: number;
}

@Component({
  selector: 'app-metrics-line-chart',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="line-chart">
      @if (title()) {
        <header class="line-chart__header">
          <h4 class="line-chart__title">
            @if (titleIsI18nKey()) { {{ title() | translate }} } @else { {{ title() }} }
          </h4>

          <div class="line-chart__legend">
            @for (s of series(); track s.key) {
              <span class="legend-item">
                <span class="legend-dot" [style.background]="s.color"></span>
                <span class="legend-item__label">{{ s.label }}</span>
              </span>
            }
          </div>
        </header>
      }

      @if (!hasData()) {
        <div class="line-chart__empty">
          {{ 'service.metrics.chart.empty' | translate }}
        </div>
      } @else {
        <div class="line-chart__body" [style.height.px]="heightValue()">
          <svg class="line-chart__svg"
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
            @if (showGrid()) {
              @for (t of xTicks(); track t.index) {
                <line class="grid-line grid-line--vertical"
                      [attr.x1]="t.x"
                      [attr.x2]="t.x"
                      [attr.y1]="paddingTop"
                      [attr.y2]="heightValue() - paddingBottom"
                      [attr.stroke]="gridColor" />
              }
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
            @for (t of xTicks(); track t.index) {
              <text class="axis-label axis-label--x"
                    [attr.x]="t.x"
                    [attr.y]="heightValue() - paddingBottom + 18"
                    text-anchor="middle"
                    [attr.fill]="textColor">
                {{ t.label }}
              </text>
            }
            @if (thresholdY(); as ty) {
              <line class="threshold-line"
                    [attr.x1]="paddingLeft"
                    [attr.x2]="viewBoxWidth - paddingRight"
                    [attr.y1]="ty"
                    [attr.y2]="ty"
                    [attr.stroke]="thresholdColor()"
                    stroke-dasharray="4 4"
                    stroke-width="1.5" />
              @if (thresholdLabelText(); as lbl) {
                <text class="threshold-label"
                      [attr.x]="viewBoxWidth - paddingRight - 4"
                      [attr.y]="thresholdLabelY()"
                      text-anchor="end"
                      [attr.fill]="thresholdColor()">
                  {{ lbl }}
                </text>
              }
            }
            @for (s of seriesPaths(); track s.key) {
              <path class="series-path"
                    [attr.d]="s.path"
                    fill="none"
                    [attr.stroke]="s.color"
                    stroke-width="2"
                    stroke-linejoin="round"
                    stroke-linecap="round"
                    [attr.stroke-dasharray]="s.dashed ? '5 4' : null" />
            }
            @if (hoveredIndex() !== null) {
              <line class="hover-line"
                    [attr.x1]="hoveredX()"
                    [attr.x2]="hoveredX()"
                    [attr.y1]="paddingTop"
                    [attr.y2]="heightValue() - paddingBottom"
                    [attr.stroke]="axisColor"
                    stroke-dasharray="2 3"
                    opacity="0.6" />
              @for (s of seriesPaths(); track s.key) {
                @for (p of s.points; track p.bucket) {
                  @if (p.x === hoveredX()) {
                    <circle class="hover-dot"
                            [attr.cx]="p.x"
                            [attr.cy]="p.y"
                            r="4"
                            [attr.fill]="s.color"
                            stroke="#fff"
                            stroke-width="2" />
                  }
                }
              }
            }
          </svg>

          @if (hoveredIndex() !== null && hoverValues().length > 0) {
            <div class="chart-tooltip"
                 [style.left.px]="(hoveredX() / viewBoxWidth) * 100"
                 style="transform: translateX(-50%)">
              <div class="chart-tooltip__header">{{ hoverBucketLabel() }}</div>
              @for (hv of hoverValues(); track hv.key) {
                <div class="chart-tooltip__row">
                  <span class="chart-tooltip__swatch" [style.background]="hv.color"></span>
                  <span class="chart-tooltip__label">{{ hv.label }}</span>
                  <span class="chart-tooltip__value">{{ hv.value !== null ? hv.value : '—' }}</span>
                </div>
              }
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
      --danger:        #b91c1c;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      --easing:       cubic-bezier(0.16, 1, 0.3, 1);
      display: block;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .line-chart {
      display: flex;
      flex-direction: column;
      gap: 12px;
      padding: 20px 24px;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 16px;
    }

    .line-chart__header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      flex-wrap: wrap;
    }

    .line-chart__title {
      margin: 0;
      font-family: var(--font-sans);
      font-size: 15px;
      font-weight: 500;
      line-height: 1.4;
      color: var(--ink);
      text-transform: none;
      letter-spacing: 0;
    }

    .line-chart__legend { display: inline-flex; align-items: center; gap: 12px; flex-wrap: wrap; }

    .legend-item {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      font-size: 11px;
      color: var(--muted);
      line-height: 1.7;
      white-space: nowrap;
    }

    .legend-dot {
      width: 5px;
      height: 5px;
      border-radius: 50%;
      flex-shrink: 0;
    }

    .line-chart__empty {
      padding: 48px 20px;
      text-align: center;
      color: var(--muted);
      font-size: 12px;
      line-height: 1.7;
    }

    .line-chart__body { position: relative; width: 100%; min-height: 120px; }
    .line-chart__svg { display: block; width: 100%; height: 100%; }

    .grid-line { stroke-width: 1; opacity: 0.9; }
    .grid-line--vertical { opacity: 0.5; }

    .axis-label {
      font-family: var(--font-sans);
      font-size: 10px;
      font-variant-numeric: tabular-nums;
      user-select: none;
    }

    .series-path { transition: opacity 150ms var(--easing); }
    .threshold-line { opacity: 0.85; }

    .threshold-label {
      font-family: var(--font-sans);
      font-size: 10px;
      font-weight: 500;
      user-select: none;
      font-variant-numeric: tabular-nums;
    }

    .hover-dot { pointer-events: none; }

    .chart-tooltip {
      position: absolute;
      top: 8px;
      z-index: 10;
      min-width: 160px;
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

    .chart-tooltip__row { display: flex; align-items: center; gap: 6px; padding: 2px 0; }

    .chart-tooltip__swatch {
      width: 8px;
      height: 8px;
      border-radius: 2px;
      flex-shrink: 0;
    }

    .chart-tooltip__label { flex: 1; color: rgba(255, 255, 255, 0.85); }
    .chart-tooltip__value { font-weight: 500; font-variant-numeric: tabular-nums; }
  `],
})
export class MetricsLineChartComponent {
  readonly title = input<string>('');
  readonly titleIsI18nKey = input<boolean>(true);
  readonly series = input.required<readonly LineChartSeries[]>();
  readonly granularity = input<'hour' | 'day' | 'week' | 'month'>('day');
  readonly height = input<number>(220);
  readonly yFormat = input<LineChartYFormat>({ type: 'compact' });
  readonly thresholdValue = input<number | null>(null);
  readonly thresholdLabel = input<string | null>(null);
  readonly thresholdColor = input<string>('#b91c1c');
  readonly showGrid = input<boolean>(true);
  readonly forceZeroBaseline = input<boolean>(false);
  readonly yTickCount = input<number>(4);

  readonly pointClick = output<{ bucket: string; value: number; seriesKey: string }>();

  protected readonly viewBoxWidth = 800;
  protected readonly paddingLeft = 56;
  protected readonly paddingRight = 16;
  protected readonly paddingTop = 16;
  protected readonly paddingBottom = 32;
  protected readonly gridColor = '#e9edf2';
  protected readonly axisColor = '#dce2e9';
  protected readonly textColor = '#637083';

  protected readonly hoveredIndex = signal<number | null>(null);
  protected readonly hoveredX = signal<number>(0);

  protected readonly allBuckets = computed<string[]>(() => {
    const buckets = new Set<string>();
    for (const s of this.series()) for (const p of s.data) buckets.add(p.bucket);
    return Array.from(buckets).sort((a, b) => {
      const am = Date.parse(a);
      const bm = Date.parse(b);
      if (!Number.isFinite(am) || !Number.isFinite(bm)) return a.localeCompare(b);
      return am - bm;
    });
  });

  protected readonly bucketCount = computed(() => this.allBuckets().length);
  protected readonly hasData = computed(() => this.bucketCount() > 0);

  protected readonly yScale = computed(() => {
    let min = Number.POSITIVE_INFINITY;
    let max = Number.NEGATIVE_INFINITY;
    for (const s of this.series()) {
      for (const p of s.data) {
        if (Number.isFinite(p.value)) {
          if (p.value < min) min = p.value;
          if (p.value > max) max = p.value;
        }
      }
    }
    if (!Number.isFinite(min) || !Number.isFinite(max)) { min = 0; max = 1; }
    if (this.forceZeroBaseline() && min > 0) min = 0;
    if (min === max) max = min + Math.max(1, Math.abs(min) * 0.1);
    return niceScale(min, max, this.yTickCount());
  });

  protected readonly heightValue = computed(() => Math.max(120, this.height()));

  protected readonly yTicks = computed(() =>
    this.yScale().ticks.map((t) => ({
      value: t,
      y: this.projectYValue(t),
      label: this.formatYValue(t),
    })),
  );

  protected readonly xTicks = computed(() => {
    const buckets = this.allBuckets();
    const n = buckets.length;
    if (n === 0) return [];
    const maxLabels = 8;
    const step = Math.max(1, Math.ceil(n / maxLabels));
    const indices: number[] = [];
    for (let i = 0; i < n; i += step) indices.push(i);
    if (indices[indices.length - 1] !== n - 1) indices.push(n - 1);
    return indices.map((i) => ({
      index: i,
      x: this.projectXIndex(i),
      label: this.formatBucket(buckets[i]),
    }));
  });

  protected readonly seriesPaths = computed(() =>
    this.series().map((s) => ({
      key: s.key,
      color: s.color,
      dashed: s.dashed === true,
      points: this.buildSeriesPoints(s),
      path: this.buildSeriesPath(s),
    })),
  );

  protected readonly thresholdY = computed<number | null>(() => {
    const v = this.thresholdValue();
    if (v === null || v === undefined || !Number.isFinite(v)) return null;
    return this.projectYValue(v);
  });

  protected readonly thresholdLabelText = computed(() => this.thresholdLabel());

  protected readonly thresholdLabelY = computed<number | null>(() => {
    const y = this.thresholdY();
    if (y === null) return null;
    return Math.max(12, y - 4);
  });

  protected readonly hoverValues = computed(() => {
    const idx = this.hoveredIndex();
    if (idx === null) return [];
    const buckets = this.allBuckets();
    if (idx < 0 || idx >= buckets.length) return [];
    const bucket = buckets[idx];
    return this.series().map((s) => {
      const point = s.data.find((p) => p.bucket === bucket);
      return {
        key: s.key,
        label: s.label,
        color: s.color,
        value: point?.value ?? null,
      };
    });
  });

  protected readonly hoverBucketLabel = computed(() => {
    const idx = this.hoveredIndex();
    if (idx === null) return '';
    const buckets = this.allBuckets();
    if (idx < 0 || idx >= buckets.length) return '';
    return this.formatBucket(buckets[idx]);
  });

  protected onSvgMouseMove(event: MouseEvent): void {
    const svg = event.currentTarget as SVGSVGElement | null;
    if (!svg) return;
    const rect = svg.getBoundingClientRect();
    if (rect.width <= 0) return;
    const relativeX = ((event.clientX - rect.left) / rect.width) * this.viewBoxWidth;
    const usableWidth = this.viewBoxWidth - this.paddingLeft - this.paddingRight;
    const n = this.bucketCount();
    if (n === 0) { this.hoveredIndex.set(null); return; }
    let idx: number;
    if (n === 1) { idx = 0; } else {
      const ratio = Math.max(0, Math.min(1, (relativeX - this.paddingLeft) / usableWidth));
      idx = Math.round(ratio * (n - 1));
    }
    this.hoveredIndex.set(idx);
    this.hoveredX.set(this.projectXIndex(idx));
  }

  protected onSvgMouseLeave(): void { this.hoveredIndex.set(null); }

  protected onPointClick(seriesKey: string, point: LineChartPoint): void {
    this.pointClick.emit({ bucket: point.bucket, value: point.value, seriesKey });
  }

  private buildSeriesPoints(series: LineChartSeries): Array<{
    x: number; y: number; bucket: string; value: number; key: string;
  }> {
    const bucketIndex = new Map<string, number>();
    this.allBuckets().forEach((b, i) => bucketIndex.set(b, i));
    return series.data
      .filter((p) => Number.isFinite(p.value) && bucketIndex.has(p.bucket))
      .map((p) => {
        const i = bucketIndex.get(p.bucket)!;
        return {
          x: this.projectXIndex(i),
          y: this.projectYValue(p.value),
          bucket: p.bucket,
          value: p.value,
          key: series.key,
        };
      });
  }

  private buildSeriesPath(series: LineChartSeries): string {
    const points = this.buildSeriesPoints(series);
    if (points.length === 0) return '';
    return points.map((p, i) => `${i === 0 ? 'M' : 'L'}${p.x.toFixed(2)},${p.y.toFixed(2)}`).join(' ');
  }

  private projectYValue(value: number): number {
    return projectY(value, this.yScale(), this.heightValue(), this.paddingTop, this.paddingBottom);
  }

  private projectXIndex(index: number): number {
    return projectX(index, this.bucketCount(), this.viewBoxWidth, this.paddingLeft, this.paddingRight);
  }

  private formatBucket(bucket: string): string {
    return formatBucketLabel(bucket, bucket, this.granularity());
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