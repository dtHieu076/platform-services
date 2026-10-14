import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';

import { niceScale, projectX, projectY } from '../../utils/chart-scale.util';
import { CHART_PALETTE } from '../../utils/chart-color.util';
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
  templateUrl: './metrics-area-chart.component.html',
  styleUrl: './metrics-area-chart.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MetricsAreaChartComponent {
  // ============================================================
  // INPUTS
  // ============================================================

  readonly title = input<string>('');
  readonly titleIsI18nKey = input<boolean>(true);

  readonly data = input.required<readonly AreaChartPoint[]>();

  readonly granularity = input<'hour' | 'day' | 'week' | 'month'>('day');
  readonly height = input<number>(200);
  readonly yFormat = input<AreaChartYFormat>({ type: 'compact' });

  /** Màu đường chính. */
  readonly lineColor = input<string>(CHART_PALETTE.primary);

  /** Màu vùng fill bên dưới đường. */
  readonly fillColor = input<string>(CHART_PALETTE.primarySoft);

  readonly yTickCount = input<number>(4);

  // ============================================================
  // OUTPUTS
  // ============================================================

  readonly pointClick = output<AreaChartPoint>();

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

  /** Path line: M...L... */
  protected readonly linePath = computed(() => {
    const pts = this.points();
    if (pts.length === 0) return '';
    return pts.map((p, i) => `${i === 0 ? 'M' : 'L'}${p.x.toFixed(2)},${p.y.toFixed(2)}`).join(' ');
  });

  /** Path area: line path + line xuống baseline + đóng lại. */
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

  // ============================================================
  // HANDLERS
  // ============================================================

  protected onSvgMouseMove(event: MouseEvent): void {
    const svg = event.currentTarget as SVGSVGElement | null;
    if (!svg) return;

    const rect = svg.getBoundingClientRect();
    if (rect.width <= 0) return;

    const relativeX = ((event.clientX - rect.left) / rect.width) * this.viewBoxWidth;
    const usableWidth = this.viewBoxWidth - this.paddingLeft - this.paddingRight;
    const n = this.points().length;
    if (n === 0) {
      this.hoveredIndex.set(null);
      return;
    }
    if (n === 1) {
      this.hoveredIndex.set(0);
      return;
    }
    const ratio = Math.max(0, Math.min(1, (relativeX - this.paddingLeft) / usableWidth));
    this.hoveredIndex.set(Math.round(ratio * (n - 1)));
  }

  protected onSvgMouseLeave(): void {
    this.hoveredIndex.set(null);
  }

  protected onPointClick(): void {
    const p = this.hoveredPoint();
    if (p) {
      this.pointClick.emit({ bucket: p.bucket, value: p.value });
    }
  }

  // ============================================================
  // HELPERS
  // ============================================================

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
