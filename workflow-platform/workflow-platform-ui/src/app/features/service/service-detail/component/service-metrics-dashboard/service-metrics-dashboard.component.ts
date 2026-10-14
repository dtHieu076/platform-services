import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TranslatePipe } from '@ngx-translate/core';

import { Store } from '@ngrx/store';

import { MetricsGranularity, MetricsGranularityInput, MetricsPreset } from '../../../models/metricsGranularity';
import { ServiceMetricsRangeResponse } from '../../../models/serviceMetricsRangeResponse';
import { ServiceMetricsResponse } from '../../../models/serviceMetricsResponse';
import { MetricsRangePickerComponent } from '../metrics-range-picker/metrics-range-picker.component';
import { MetricsKpiCardComponent } from '../metrics-kpi-card/metrics-kpi-card.component';
import { MetricsLineChartComponent } from '../metrics-line-chart/metrics-line-chart.component';
import { MetricsBarChartComponent } from '../metrics-bar-chart/metrics-bar-chart.component';
import { MetricsAreaChartComponent } from '../metrics-area-chart/metrics-area-chart.component';
import { BarChartItem } from '../metrics-bar-chart/metrics-bar-chart.component';
import { AreaChartPoint } from '../metrics-area-chart/metrics-area-chart.component';
import { LineChartSeries } from '../metrics-line-chart/metrics-line-chart.component';
import { CHART_PALETTE, PERCENTILE_COLORS } from '../../utils/chart-color.util';
import { ServiceDetailActions } from '../../store/service-detail.action';
import { ServiceDetailState } from '../../types/service-detail.state';

interface MetricsRangeSlice {
  filter: {
    preset: MetricsPreset;
    from: string;
    to: string;
    granularity: MetricsGranularityInput;
    comparePrevious: boolean;
  };
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  data: ServiceMetricsRangeResponse | null;
  error: { code: string; message: string } | null;
}

@Component({
  selector: 'app-service-metrics-dashboard',
  standalone: true,
  imports: [
    CommonModule,
    TranslatePipe,
    MetricsRangePickerComponent,
    MetricsKpiCardComponent,
    MetricsLineChartComponent,
    MetricsBarChartComponent,
    MetricsAreaChartComponent,
  ],
  templateUrl: './service-metrics-dashboard.component.html',
  styleUrl: './service-metrics-dashboard.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ServiceMetricsDashboardComponent {
  private readonly store = inject(Store<{ serviceDetail: ServiceDetailState }>);

  // ============================================================
  // INPUTS
  // ============================================================

  /** Slice metricsRange từ service detail state. */
  readonly metricsRange = input.required<MetricsRangeSlice>();

  // ============================================================
  // OUTPUTS
  // ============================================================

  /** Emit khi user click 1 bar failure → parent mở drilldown panel. */
  readonly failureBucketClick = output<{ bucket: string; value: number }>();

  protected readonly CHART_COLORS = {
    primary: CHART_PALETTE.primary,
    primarySoft: CHART_PALETTE.primarySoft,
    success: CHART_PALETTE.success,
    danger: CHART_PALETTE.danger,
    dangerSoft: CHART_PALETTE.dangerSoft,
    warning: CHART_PALETTE.warning,
  } as const;

  // ============================================================
  // COMPUTED
  // ============================================================

  protected readonly filter = computed(() => this.metricsRange().filter);
  protected readonly status = computed(() => this.metricsRange().status);
  protected readonly data = computed(() => this.metricsRange().data);
  protected readonly error = computed(() => this.metricsRange().error);

  protected readonly loading = computed(() => this.status() === 'loading');
  protected readonly hasData = computed(() => {
    const d = this.data();
    return !!d && d.items.length > 0;
  });

  protected readonly granularity = computed<MetricsGranularity>(() => {
    const d = this.data();
    return d ? d.granularity : 'day';
  });

  protected readonly showPrevious = computed(
    () => this.filter().comparePrevious && (this.data()?.previousItems?.length ?? 0) > 0,
  );

  // ============================================================
  // KPI CARDS
  // ============================================================

  protected readonly summary = computed(() => {
    const d = this.data();
    return d ? d.summary : null;
  });

  protected readonly comparison = computed(() => {
    const d = this.data();
    return d ? d.comparison : null;
  });

  // ============================================================
  // CHART DATA — THROUGHPUT (area)
  // ============================================================

  protected readonly throughputPoints = computed<readonly AreaChartPoint[]>(() => {
    const d = this.data();
    if (!d) return [];
    return d.items.map((item) => ({
      bucket: this.bucketOf(item),
      value: item.totalJobs,
    }));
  });

  // ============================================================
  // CHART DATA — SUCCESS RATE (line)
  // ============================================================

  protected readonly successRateSeries = computed<readonly LineChartSeries[]>(() => {
    const d = this.data();
    if (!d) return [];

    const currentData = d.items.map((item) => ({
      bucket: this.bucketOf(item),
      value: item.successRate,
    }));

    const series: LineChartSeries[] = [
      {
        key: 'current',
        label: 'Hiện tại',
        color: CHART_PALETTE.success,
        data: currentData,
      },
    ];

    if (this.showPrevious()) {
      series.push({
        key: 'previous',
        label: 'Kỳ trước',
        color: CHART_PALETTE.axis,
        dashed: true,
        data: d.previousItems.map((item) => ({
          bucket: this.bucketOf(item),
          value: item.successRate,
        })),
      });
    }

    return series;
  });

  // ============================================================
  // CHART DATA — LATENCY PERCENTILES (line)
  // ============================================================

  protected readonly latencySeries = computed<readonly LineChartSeries[]>(() => {
    const d = this.data();
    if (!d) return [];

    const buildSeries = (
      key: 'p50' | 'p95' | 'p99',
      color: string,
      selector: (item: ServiceMetricsResponse) => number | null,
    ): LineChartSeries => ({
      key,
      label: key.toUpperCase(),
      color,
      data: d.items
        .map((item) => ({ bucket: this.bucketOf(item), value: selector(item) }))
        .filter((p): p is { bucket: string; value: number } => p.value !== null),
    });

    return [
      buildSeries('p50', PERCENTILE_COLORS.p50, (i) => i.p50Ms),
      buildSeries('p95', PERCENTILE_COLORS.p95, (i) => i.p95Ms),
      buildSeries('p99', PERCENTILE_COLORS.p99, (i) => i.p99Ms),
    ].filter((s) => s.data.length > 0);
  });

  // ============================================================
  // CHART DATA — FAILURE (bar)
  // ============================================================

  protected readonly failureItems = computed<readonly BarChartItem[]>(() => {
    const d = this.data();
    if (!d) return [];
    return d.items.map((item) => ({
      bucket: this.bucketOf(item),
      value: item.failureCount,
    }));
  });

  protected readonly previousFailureItems = computed<readonly BarChartItem[]>(() => {
    const d = this.data();
    if (!d || !this.showPrevious()) return [];
    return d.previousItems.map((item) => ({
      bucket: this.bucketOf(item),
      value: item.failureCount,
    }));
  });

  // ============================================================
  // HANDLERS
  // ============================================================

  protected onPresetChange(payload: { preset: MetricsPreset; from: string; to: string }): void {
    this.store.dispatch(ServiceDetailActions.setMetricsRangePreset(payload));
  }

  protected onCustomRangeChange(payload: { from: string; to: string }): void {
    this.store.dispatch(ServiceDetailActions.setMetricsRangeCustom(payload));
  }

  protected onGranularityChange(granularity: MetricsGranularityInput): void {
    this.store.dispatch(ServiceDetailActions.setMetricsGranularity({ granularity }));
  }

  protected onCompareChange(comparePrevious: boolean): void {
    this.store.dispatch(ServiceDetailActions.toggleMetricsCompare({ comparePrevious }));
  }

  protected onFailureBarClick(item: BarChartItem): void {
    this.failureBucketClick.emit({ bucket: item.bucket, value: item.value });
  }

  protected onRetry(): void {
    const data = this.data();
    if (!data) return;
    // Dispatch load lại — serviceId lấy từ filter hiện tại thông qua effect.
    // Cách đơn giản nhất: dispatch lại chính range hiện tại.
    this.store.dispatch(
      ServiceDetailActions.setMetricsRangeCustom({
        from: data.from,
        to: data.to,
      }),
    );
  }

  // ============================================================
  // PRIVATE HELPERS
  // ============================================================

  /**
   * Chọn key cho trục X:
   * - granularity=hour → dùng `bucket` (ISO instant) để phân biệt các giờ trong cùng ngày.
   * - granularity khác → dùng `date` (ISO date, đủ để phân biệt).
   */
  private bucketOf(item: ServiceMetricsResponse): string {
    if (this.granularity() === 'hour' && item.bucket) {
      return item.bucket;
    }
    return item.date;
  }
}
