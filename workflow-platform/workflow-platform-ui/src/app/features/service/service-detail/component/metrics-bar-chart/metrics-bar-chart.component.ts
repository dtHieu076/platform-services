import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';

import { niceScale, projectX, projectY } from '../../utils/chart-scale.util';
import { CHART_PALETTE } from '../../utils/chart-color.util';
import { formatBucketLabel } from '../../utils/metrics-formatter.util';
import { TranslatePipe } from '@ngx-translate/core';

export interface BarChartItem {
  /** ISO instant hoặc ISO date. */
  readonly bucket: string;
  readonly value: number;
  /** Label optional override — mặc định format theo granularity. */
  readonly label?: string;
  /** Có phải "kỳ trước" không (hiển thị mờ hơn). */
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
  templateUrl: './metrics-bar-chart.component.html',
  styleUrl: './metrics-bar-chart.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MetricsBarChartComponent {
  // ============================================================
  // INPUTS
  // ============================================================

  readonly title = input<string>('');
  readonly titleIsI18nKey = input<boolean>(true);

  /** Items chính. */
  readonly items = input.required<readonly BarChartItem[]>();

  /** Items kỳ trước (optional — hiển thị cạnh items chính). */
  readonly previousItems = input<readonly BarChartItem[]>([]);

  readonly granularity = input<'hour' | 'day' | 'week' | 'month'>('day');

  readonly height = input<number>(200);
  readonly yFormat = input<BarChartYFormat>({ type: 'compact' });

  /** Màu bar chính. */
  readonly barColor = input<string>(CHART_PALETTE.primary);

  /** Màu bar kỳ trước. */
  readonly previousBarColor = input<string>('#c7d2fe');

  /** Số tick Y. */
  readonly yTickCount = input<number>(4);

  // ============================================================
  // OUTPUTS
  // ============================================================

  readonly barClick = output<BarChartItem>();

  // ============================================================
  // CONSTANTS
  // ============================================================

  protected readonly viewBoxWidth = 800;
  protected readonly paddingLeft = 56;
  protected readonly paddingRight = 16;
  protected readonly paddingTop = 12;
  protected readonly paddingBottom = 32;

  protected readonly gridColor = CHART_PALETTE.grid;
  protected readonly textColor = CHART_PALETTE.text;

  // ============================================================
  // LOCAL UI STATE
  // ============================================================

  protected readonly hoveredIndex = signal<number | null>(null);

  // ============================================================
  // COMPUTED
  // ============================================================

  protected readonly hasData = computed(() => this.items().length > 0);

  protected readonly heightValue = computed(() => Math.max(120, this.height()));

  protected readonly yScale = computed(() => {
    let max = 0;
    for (const it of this.items()) {
      if (Number.isFinite(it.value) && it.value > max) max = it.value;
    }
    for (const it of this.previousItems()) {
      if (Number.isFinite(it.value) && it.value > max) max = it.value;
    }
    if (max <= 0) {
      max = 1;
    }
    return niceScale(0, max, this.yTickCount());
  });

  protected readonly yTicks = computed(() =>
    this.yScale().ticks.map((t) => ({
      value: t,
      y: this.projectYValue(t),
      label: this.formatYValue(t),
    })),
  );

  /**
   * Mỗi slot = 1 bucket. Nếu có previousItems, mỗi slot render 2 bar cạnh nhau.
   * Width của slot tính theo số items chính (previous phải cùng length).
   */
  protected readonly slots = computed(() => {
    const mainItems = this.items();
    const prevItems = this.previousItems();
    const n = mainItems.length;
    if (n === 0) return [];

    const usableWidth = this.viewBoxWidth - this.paddingLeft - this.paddingRight;
    const slotWidth = usableWidth / n;
    const hasPrevious = prevItems.length === n;

    // Bar chiếm 70% slot, chia đôi nếu có previous.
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

      const prevBar =
        hasPrevious && prevItems[i]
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

  // ============================================================
  // HANDLERS
  // ============================================================

  protected onBarHover(index: number): void {
    this.hoveredIndex.set(index);
  }

  protected onBarLeave(): void {
    this.hoveredIndex.set(null);
  }

  protected onBarClick(slot: { main: { item: BarChartItem } }): void {
    this.barClick.emit(slot.main.item);
  }

  // ============================================================
  // HELPERS
  // ============================================================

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
      case 'integer':
        return new Intl.NumberFormat('vi-VN').format(Math.round(value));
      case 'compact':
        return this.compactNumber(value);
      case 'percent':
        return `${(value * 100).toFixed(decimals)}%`;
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
