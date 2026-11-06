import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';

import { niceScale, projectX, projectY } from '../../utils/chart-scale.util';
import { formatBucketLabel } from '../../utils/metrics-formatter.util';
import { TranslatePipe } from '@ngx-translate/core';

export interface BarChartItem {
  readonly bucket: string;
  readonly value: number;
  readonly label?: string;
  readonly isPrevious?: boolean;
}

export interface BarChartYFormat {
  readonly type: 'integer' | 'compact' | 'percent' | 'duration-ms';
  readonly decimals?: number;
}

@Component({
  selector: 'app-metrics-bar-chart',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="bar-chart">
      @if (title()) {
        <header class="bar-chart__header">
          <h4 class="bar-chart__title">
            @if (titleIsI18nKey()) { {{ title() | translate }} } @else { {{ title() }} }
          </h4>

          @if (previousItems().length > 0) {
            <div class="bar-chart__legend">
              <span class="legend-item">
                <span class="legend-dot" [style.background]="barColor()"></span>
                <span>{{ 'service.metrics.chart.currentPeriod' | translate }}</span>
              </span>
              <span class="legend-item">
                <span class="legend-dot" [style.background]="previousBarColor()"></span>
                <span>{{ 'service.metrics.chart.previousPeriod' | translate }}</span>
              </span>
            </div>
          }
        </header>
      }

      @if (!hasData()) {
        <div class="bar-chart__empty">
          {{ 'service.metrics.chart.empty' | translate }}
        </div>
      } @else {
        <div class="bar-chart__body" [style.height.px]="heightValue()">
          <svg class="bar-chart__svg"
               [attr.viewBox]="'0 0 ' + viewBoxWidth + ' ' + heightValue()"
               preserveAspectRatio="none"
               role="img"
               [attr.aria-label]="title()">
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

            @for (slot of slots(); track slot.index) {
              @if (slot.previous) {
                <rect class="bar bar--previous"
                      [attr.x]="slot.previous.x"
                      [attr.y]="slot.previous.y"
                      [attr.width]="slot.previous.width"
                      [attr.height]="slot.previous.height"
                      [attr.fill]="previousBarColor()"
                      rx="2" ry="2" />
              }
              <rect class="bar bar--main"
                    [class.bar--hovered]="hoveredIndex() === slot.index"
                    [attr.x]="slot.main.x"
                    [attr.y]="slot.main.y"
                    [attr.width]="slot.main.width"
                    [attr.height]="slot.main.height"
                    [attr.fill]="barColor()"
                    rx="2" ry="2"
                    (mouseenter)="onBarHover(slot.index)"
                    (mouseleave)="onBarLeave()"
                    (click)="onBarClick(slot)" />
            }

            @for (t of xLabels(); track t.index) {
              <text class="axis-label axis-label--x"
                    [attr.x]="t.x"
                    [attr.y]="heightValue() - paddingBottom + 18"
                    text-anchor="middle"
                    [attr.fill]="textColor">
                {{ t.label }}
              </text>
            }
          </svg>

          @if (hoveredSlot(); as slot) {
            <div class="chart-tooltip" [style.left.%]="(slot.centerX / viewBoxWidth) * 100">
              <div class="chart-tooltip__header">{{ slot.label }}</div>
              <div class="chart-tooltip__row">
                <span class="chart-tooltip__swatch" [style.background]="barColor()"></span>
                <span class="chart-tooltip__value">{{ slot.main.item.value }}</span>
              </div>
              @if (slot.previous) {
                <div class="chart-tooltip__row">
                  <span class="chart-tooltip__swatch" [style.background]="previousBarColor()"></span>
                  <span class="chart-tooltip__value">{{ slot.previous.item.value }}</span>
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
      --font-sans:    'Be Vietnam Pro', sans-serif;
      --easing:       cubic-bezier(0.16, 1, 0.3, 1);
      display: block;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .bar-chart {
      display: flex;
      flex-direction: column;
      gap: 12px;
      padding: 20px 24px;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 16px;
    }

    .bar-chart__header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      flex-wrap: wrap;
    }

    .bar-chart__title {
      margin: 0;
      font-family: var(--font-sans);
      font-size: 15px;
      font-weight: 500;
      line-height: 1.4;
      color: var(--ink);
      text-transform: none;
      letter-spacing: 0;
    }

    .bar-chart__legend { display: inline-flex; align-items: center; gap: 14px; }

    .legend-item {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      font-size: 11px;
      color: var(--muted);
      line-height: 1.7;
    }

    .legend-dot {
      width: 5px;
      height: 5px;
      border-radius: 50%;
      flex-shrink: 0;
    }

    .bar-chart__empty {
      padding: 48px 20px;
      text-align: center;
      color: var(--muted);
      font-size: 12px;
      line-height: 1.7;
    }

    .bar-chart__body {
      position: relative;
      width: 100%;
      min-height: 120px;
    }

    .bar-chart__svg { display: block; width: 100%; height: 100%; }

    .grid-line { stroke-width: 1; opacity: 0.9; }

    .axis-label {
      font-family: var(--font-sans);
      font-size: 10px;
      font-variant-numeric: tabular-nums;
      user-select: none;
    }

    .bar {
      transition: opacity 120ms var(--easing), filter 120ms var(--easing);
    }
    .bar--main { cursor: pointer; }
    .bar--main:hover, .bar--main.bar--hovered { filter: brightness(1.08); }
    .bar--previous { opacity: 0.7; }

    .chart-tooltip {
      position: absolute;
      top: 8px;
      transform: translateX(-50%);
      z-index: 10;
      min-width: 120px;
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

    .chart-tooltip__value { font-weight: 500; font-variant-numeric: tabular-nums; }
  `],
})
export class MetricsBarChartComponent {
  readonly title = input<string>('');
  readonly titleIsI18nKey = input<boolean>(true);
  readonly items = input.required<readonly BarChartItem[]>();
  readonly previousItems = input<readonly BarChartItem[]>([]);
  readonly granularity = input<'hour' | 'day' | 'week' | 'month'>('day');
  readonly height = input<number>(200);
  readonly yFormat = input<BarChartYFormat>({ type: 'compact' });
  readonly barColor = input<string>('#14284b');
  readonly previousBarColor = input<string>('#dce2e9');
  readonly yTickCount = input<number>(4);

  readonly barClick = output<BarChartItem>();

  protected readonly viewBoxWidth = 800;
  protected readonly paddingLeft = 56;
  protected readonly paddingRight = 16;
  protected readonly paddingTop = 12;
  protected readonly paddingBottom = 32;
  protected readonly gridColor = '#e9edf2';
  protected readonly textColor = '#637083';

  protected readonly hoveredIndex = signal<number | null>(null);

  protected readonly hasData = computed(() => this.items().length > 0);
  protected readonly heightValue = computed(() => Math.max(120, this.height()));

  protected readonly yScale = computed(() => {
    let max = 0;
    for (const it of this.items()) if (Number.isFinite(it.value) && it.value > max) max = it.value;
    for (const it of this.previousItems()) if (Number.isFinite(it.value) && it.value > max) max = it.value;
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

  protected readonly slots = computed(() => {
    const mainItems = this.items();
    const prevItems = this.previousItems();
    const n = mainItems.length;
    if (n === 0) return [];

    const usableWidth = this.viewBoxWidth - this.paddingLeft - this.paddingRight;
    const slotWidth = usableWidth / n;
    const hasPrevious = prevItems.length === n;
    const groupWidth = slotWidth * 0.7;
    const barWidth = hasPrevious ? groupWidth / 2 - 1 : groupWidth;

    const result = [];
    for (let i = 0; i < n; i++) {
      const slotCenter = projectX(i, n, this.viewBoxWidth, this.paddingLeft, this.paddingRight);
      const groupLeft = slotCenter - groupWidth / 2;
      const main = mainItems[i];
      const mainX = hasPrevious ? groupLeft + barWidth + 2 : groupLeft;
      const mainBar = {
        x: mainX,
        width: barWidth,
        y: this.projectYValue(main.value),
        height: this.barHeight(main.value),
        item: main,
      };
      const prevBar = hasPrevious && prevItems[i]
        ? {
            x: groupLeft,
            width: barWidth,
            y: this.projectYValue(prevItems[i].value),
            height: this.barHeight(prevItems[i].value),
            item: prevItems[i],
          }
        : null;
      result.push({
        index: i,
        centerX: slotCenter,
        main: mainBar,
        previous: prevBar,
        label: this.formatBucket(main),
      });
    }
    return result;
  });

  protected readonly xLabels = computed(() => {
    const slots = this.slots();
    const n = slots.length;
    if (n === 0) return [];
    const maxLabels = 8;
    const step = Math.max(1, Math.ceil(n / maxLabels));
    const labels = [];
    for (let i = 0; i < n; i += step) {
      labels.push({ index: slots[i].index, x: slots[i].centerX, label: slots[i].label });
    }
    if (labels.length > 0 && labels[labels.length - 1].index !== n - 1) {
      labels.push({
        index: slots[n - 1].index,
        x: slots[n - 1].centerX,
        label: slots[n - 1].label,
      });
    }
    return labels;
  });

  protected readonly hoveredSlot = computed(() => {
    const idx = this.hoveredIndex();
    if (idx === null) return null;
    return this.slots()[idx] ?? null;
  });

  protected onBarHover(index: number): void { this.hoveredIndex.set(index); }
  protected onBarLeave(): void { this.hoveredIndex.set(null); }
  protected onBarClick(slot: { main: { item: BarChartItem } }): void {
    this.barClick.emit(slot.main.item);
  }

  private barHeight(value: number): number {
    const h = this.heightValue() - this.paddingTop - this.paddingBottom;
    const scale = this.yScale();
    const span = scale.max - scale.min;
    if (span <= 0) return 0;
    const ratio = Math.max(0, Math.min(1, (value - scale.min) / span));
    return ratio * h;
  }

  private projectYValue(value: number): number {
    return projectY(value, this.yScale(), this.heightValue(), this.paddingTop, this.paddingBottom);
  }

  private formatBucket(item: BarChartItem): string {
    if (item.label) return item.label;
    return formatBucketLabel(item.bucket, item.bucket, this.granularity());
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