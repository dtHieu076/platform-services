import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';

import { niceScale, projectX, projectY } from '../../utils/chart-scale.util';
import { CHART_PALETTE } from '../../utils/chart-color.util';
import { formatBucketLabel } from '../../utils/metrics-formatter.util';
import { TranslatePipe } from '@ngx-translate/core';

export interface LineChartSeries {
  /** Key định danh series. */
  readonly key: string;
  /** Nhãn hiển thị (đã i18n hoặc text thuần). */
  readonly label: string;
  readonly color: string;
  /** Nét đứt (dashed) — dùng cho line kỳ trước khi compare. */
  readonly dashed?: boolean;
  readonly data: readonly LineChartPoint[];
}

export interface LineChartPoint {
  /** ISO instant hoặc ISO date. */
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
  templateUrl: './metrics-line-chart.component.html',
  styleUrl: './metrics-line-chart.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MetricsLineChartComponent {
  // ============================================================
  // INPUTS
  // ============================================================

  readonly title = input<string>('');
  readonly titleIsI18nKey = input<boolean>(true);

  readonly series = input.required<readonly LineChartSeries[]>();

  /** Granularity — dùng để format label trục X. */
  readonly granularity = input<'hour' | 'day' | 'week' | 'month'>('day');

  readonly height = input<number>(220);
  readonly yFormat = input<LineChartYFormat>({ type: 'compact' });

  /** Đường threshold ngang (optional). */
  readonly thresholdValue = input<number | null>(null);
  readonly thresholdLabel = input<string | null>(null);
  readonly thresholdColor = input<string>('#dc2626');

  /** Bật/tắt hiển thị vùng grid dọc. */
  readonly showGrid = input<boolean>(true);

  /** Force min Y về 0 (thường dùng cho throughput/failure). */
  readonly forceZeroBaseline = input<boolean>(false);

  /** Số tick trục Y mong muốn. */
  readonly yTickCount = input<number>(4);

  // ============================================================
  // OUTPUTS
  // ============================================================

  readonly pointClick = output<{ bucket: string; value: number; seriesKey: string }>();

  // ============================================================
  // CONSTANTS
  // ============================================================

  protected readonly viewBoxWidth = 800;
  protected readonly paddingLeft = 56;
  protected readonly paddingRight = 16;
  protected readonly paddingTop = 16;
  protected readonly paddingBottom = 32;

  protected readonly gridColor = CHART_PALETTE.grid;
  protected readonly axisColor = CHART_PALETTE.axis;
  protected readonly textColor = CHART_PALETTE.text;

  // ============================================================
  // LOCAL UI STATE (hover tooltip)
  // ============================================================

  protected readonly hoveredIndex = signal<number | null>(null);

  protected readonly hoveredX = signal<number>(0);

  // ============================================================
  // COMPUTED — DOMAIN
  // ============================================================

  /** Toàn bộ bucket duy nhất trên trục X — sort theo thời gian. */
  protected readonly allBuckets = computed<string[]>(() => {
    const buckets = new Set<string>();
    for (const s of this.series()) {
      for (const p of s.data) {
        buckets.add(p.bucket);
      }
    }
    return Array.from(buckets).sort((a, b) => {
      const am = Date.parse(a);
      const bm = Date.parse(b);
      if (!Number.isFinite(am) || !Number.isFinite(bm)) return a.localeCompare(b);
      return am - bm;
    });
  });

  protected readonly bucketCount = computed(() => this.allBuckets().length);

  protected readonly hasData = computed(() => this.bucketCount() > 0);

  // ============================================================
  // COMPUTED — SCALE
  // ============================================================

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

    if (!Number.isFinite(min) || !Number.isFinite(max)) {
      min = 0;
      max = 1;
    }

    if (this.forceZeroBaseline() && min > 0) {
      min = 0;
    }

    if (min === max) {
      max = min + Math.max(1, Math.abs(min) * 0.1);
    }

    return niceScale(min, max, this.yTickCount());
  });

  // ============================================================
  // COMPUTED — SVG PRIMITIVES
  // ============================================================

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

    // Hiển thị tối đa 8 nhãn trục X để không chồng chữ.
    const maxLabels = 8;
    const step = Math.max(1, Math.ceil(n / maxLabels));
    const indices: number[] = [];
    for (let i = 0; i < n; i += step) {
      indices.push(i);
    }
    // Luôn hiển thị bucket cuối nếu chưa có.
    if (indices[indices.length - 1] !== n - 1) {
      indices.push(n - 1);
    }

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

  // ============================================================
  // HOVER — mỗi index tương ứng 1 bucket trên trục X
  // ============================================================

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

  // ============================================================
  // HANDLERS
  // ============================================================

  protected onSvgMouseMove(event: MouseEvent): void {
    const svg = event.currentTarget as SVGSVGElement | null;
    if (!svg) return;

    const rect = svg.getBoundingClientRect();
    if (rect.width <= 0) return;

    // Chuyển toạ độ chuột → index bucket gần nhất.
    const relativeX = ((event.clientX - rect.left) / rect.width) * this.viewBoxWidth;
    const usableWidth = this.viewBoxWidth - this.paddingLeft - this.paddingRight;
    const n = this.bucketCount();

    if (n === 0) {
      this.hoveredIndex.set(null);
      return;
    }

    let idx: number;
    if (n === 1) {
      idx = 0;
    } else {
      const ratio = Math.max(0, Math.min(1, (relativeX - this.paddingLeft) / usableWidth));
      idx = Math.round(ratio * (n - 1));
    }

    this.hoveredIndex.set(idx);
    this.hoveredX.set(this.projectXIndex(idx));
  }

  protected onSvgMouseLeave(): void {
    this.hoveredIndex.set(null);
  }

  protected onPointClick(seriesKey: string, point: LineChartPoint): void {
    this.pointClick.emit({ bucket: point.bucket, value: point.value, seriesKey });
  }

  // ============================================================
  // HELPERS
  // ============================================================

  private buildSeriesPoints(
    series: LineChartSeries,
  ): Array<{ x: number; y: number; bucket: string; value: number; key: string }> {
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
