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
import { PERCENTILE_COLORS } from '../../utils/chart-color.util';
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
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="metrics-dashboard">
      <app-metrics-range-picker
        [preset]="filter().preset"
        [from]="filter().from"
        [to]="filter().to"
        [granularity]="filter().granularity"
        [comparePrevious]="filter().comparePrevious"
        [resolvedGranularity]="data()?.granularity ?? null"
        [disabled]="loading()"
        (presetChange)="onPresetChange($event)"
        (customRangeChange)="onCustomRangeChange($event)"
        (granularityChange)="onGranularityChange($event)"
        (compareChange)="onCompareChange($event)" />

      @if (status() === 'failed' && error(); as err) {
        <div class="state-card state-card--error">
          <svg class="state-card__icon" viewBox="0 0 24 24" fill="none" stroke="currentColor"
               stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <circle cx="12" cy="12" r="9" />
            <path d="M12 8v5M12 16.5h.01" />
          </svg>
          <div class="state-card__body">
            <strong>{{ 'service.metrics.error.title' | translate }}</strong>
            <p>{{ err.message }}</p>
          </div>
          <button type="button" class="btn btn--secondary btn--sm" (click)="onRetry()">
            {{ 'common.actions.refresh' | translate }}
          </button>
        </div>
      }

      @if (loading() && !data()) {
        <div class="state-card state-card--loading">
          <div class="spinner"></div>
          <p>{{ 'service.metrics.loading' | translate }}</p>
        </div>
      }

      @if (!loading() && data() && !hasData()) {
        <div class="state-card state-card--empty">
          <div class="empty-illustration" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <path d="M3 3v18h18" />
              <path d="M7 14l4-4 4 4 5-6" />
            </svg>
          </div>
          <h3>{{ 'service.metrics.empty.title' | translate }}</h3>
          <p>{{ 'service.metrics.empty.description' | translate }}</p>
        </div>
      }

      @if (hasData() && summary(); as s) {
        <div class="kpi-grid">
          <app-metrics-kpi-card
            label="service.metrics.kpi.totalJobs"
            [value]="s.totalJobs"
            format="integer"
            tone="primary"
            [sparkline]="s.sparklineTotalJobs"
            [deltaPct]="comparison()?.throughputDeltaPct ?? null"
            [iconPath]="'M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2'" />

          <app-metrics-kpi-card
            label="service.metrics.kpi.successRate"
            [value]="s.avgSuccessRate"
            format="percent"
            tone="success"
            [sparkline]="s.sparklineSuccessRate"
            [deltaPct]="comparison()?.successRateDeltaPct ?? null"
            [iconPath]="'M20 6L9 17l-5-5'" />

          <app-metrics-kpi-card
            label="service.metrics.kpi.failureCount"
            [value]="s.failureCount"
            format="integer"
            tone="danger"
            [iconPath]="'M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z'" />

          <app-metrics-kpi-card
            label="service.metrics.kpi.p95Latency"
            [value]="s.avgP95Ms"
            format="duration-ms"
            tone="warning"
            [deltaPct]="comparison()?.p95DeltaPct ?? null"
            [lowerIsBetter]="true"
            [iconPath]="'M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z'" />

          <app-metrics-kpi-card
            label="service.metrics.kpi.avgLatency"
            [value]="s.avgMs"
            format="duration-ms"
            tone="neutral"
            [lowerIsBetter]="true"
            [iconPath]="'M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z'" />
        </div>

        <div class="charts-grid">
          <div class="charts-grid__full">
            <app-metrics-area-chart
              title="service.metrics.chart.throughput"
              [data]="throughputPoints()"
              [granularity]="granularity()"
              [height]="220"
              [yFormat]="{ type: 'compact' }" />
          </div>

          <app-metrics-line-chart
            title="service.metrics.chart.successRate"
            [series]="successRateSeries()"
            [granularity]="granularity()"
            [height]="220"
            [yFormat]="{ type: 'percent', decimals: 1 }"
            [thresholdValue]="0.95"
            thresholdLabel="95%"
            [forceZeroBaseline]="false" />

          @if (latencySeries().length > 0) {
            <app-metrics-line-chart
              title="service.metrics.chart.latency"
              [series]="latencySeries()"
              [granularity]="granularity()"
              [height]="220"
              [yFormat]="{ type: 'duration-ms' }"
              [forceZeroBaseline]="true" />
          }

          <div class="charts-grid__full">
            <app-metrics-bar-chart
              title="service.metrics.chart.failures"
              [items]="failureItems()"
              [previousItems]="previousFailureItems()"
              [granularity]="granularity()"
              [height]="200"
              [yFormat]="{ type: 'compact' }"
              (barClick)="onFailureBarClick($event)" />
          </div>
        </div>
      }
    </section>
  `,
  styles: [`
    :host {
      --ink:           #15243b;
      --ink-strong:    #14284b;
      --ink-dark:      #1b355d;
      --muted:         #637083;
      --accent-ink:    #b6430e;
      --line:          #dce2e9;
      --line-soft:     #e9edf2;
      --surface:       #ffffff;
      --surface-soft:  #f8fafc;
      --danger:        #b91c1c;
      --danger-soft:   #fee2e2;
      --danger-border: #f0caca;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      display: block;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .metrics-dashboard {
      display: flex;
      flex-direction: column;
      gap: 20px;
    }

    .kpi-grid {
      display: grid;
      grid-template-columns: repeat(5, minmax(0, 1fr));
      gap: 12px;
    }

    @media (max-width: 1200px) { .kpi-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); } }
    @media (max-width: 768px)  { .kpi-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
    @media (max-width: 480px)  { .kpi-grid { grid-template-columns: 1fr; } }

    .charts-grid {
      display: grid;
      grid-template-columns: repeat(2, minmax(0, 1fr));
      gap: 12px;
    }
    @media (max-width: 1024px) { .charts-grid { grid-template-columns: 1fr; } }

    .charts-grid__full { grid-column: 1 / -1; }

    /* State cards */
    .state-card {
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 16px;
    }

    .state-card--loading {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 14px;
      padding: 60px 24px;
      text-align: center;
    }
    .state-card--loading p { margin: 0; font-size: 13px; color: var(--muted); }

    .state-card--error {
      display: flex;
      align-items: center;
      gap: 14px;
      padding: 18px 24px;
      background: var(--danger-soft);
      border-color: var(--danger-border);
      color: var(--danger);
    }
    .state-card__icon { width: 22px; height: 22px; flex-shrink: 0; }
    .state-card__body { flex: 1; min-width: 0; }
    .state-card__body strong { display: block; font-size: 12px; font-weight: 500; }
    .state-card__body p { margin: 2px 0 0; font-size: 12px; color: #862222; }

    .state-card--empty {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 14px;
      padding: 80px 24px;
      text-align: center;
    }
    .state-card--empty h3 { margin: 0; font-size: 15px; font-weight: 500; color: var(--ink); }
    .state-card--empty p { margin: 0; font-size: 13px; color: var(--muted); max-width: 400px; line-height: 1.7; }

    .empty-illustration {
      display: grid;
      place-items: center;
      width: 56px;
      height: 56px;
      border-radius: 12px;
      background: var(--surface-soft);
      color: var(--muted);
    }
    .empty-illustration svg { width: 26px; height: 26px; }

    .spinner {
      width: 24px; height: 24px;
      border: 2px solid var(--line-soft);
      border-top-color: var(--ink-strong);
      border-radius: 50%;
      animation: spin 0.8s linear infinite;
    }
    @keyframes spin { to { transform: rotate(360deg); } }

    .btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 6px;
      min-height: 32px;
      padding: 6px 14px;
      border: 1px solid transparent;
      border-radius: 7px;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      cursor: pointer;
      white-space: nowrap;
      transition: all 150ms cubic-bezier(0.16, 1, 0.3, 1);
    }
    .btn:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; }
    .btn:disabled { opacity: 0.5; cursor: not-allowed; }
    .btn--secondary {
      background: var(--surface);
      color: var(--ink);
      border-color: var(--line);
    }
    .btn--secondary:hover:not(:disabled) {
      background: var(--surface-soft);
      border-color: #a8b4c4;
    }
  `],
})
export class ServiceMetricsDashboardComponent {
  private readonly store = inject(Store<{ serviceDetail: ServiceDetailState }>);

  readonly metricsRange = input.required<MetricsRangeSlice>();
  readonly failureBucketClick = output<{ bucket: string; value: number }>();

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

  protected readonly summary = computed(() => this.data()?.summary ?? null);
  protected readonly comparison = computed(() => this.data()?.comparison ?? null);

  protected readonly throughputPoints = computed<readonly AreaChartPoint[]>(() => {
    const d = this.data();
    if (!d) return [];
    return d.items.map((item) => ({ bucket: this.bucketOf(item), value: item.totalJobs }));
  });

  protected readonly successRateSeries = computed<readonly LineChartSeries[]>(() => {
    const d = this.data();
    if (!d) return [];

    const currentData = d.items.map((item) => ({ bucket: this.bucketOf(item), value: item.successRate }));
    const series: LineChartSeries[] = [
      { key: 'current', label: 'Hiện tại', color: '#047857', data: currentData },
    ];

    if (this.showPrevious()) {
      series.push({
        key: 'previous',
        label: 'Kỳ trước',
        color: '#637083',
        dashed: true,
        data: d.previousItems.map((item) => ({ bucket: this.bucketOf(item), value: item.successRate })),
      });
    }
    return series;
  });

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

  protected readonly failureItems = computed<readonly BarChartItem[]>(() => {
    const d = this.data();
    if (!d) return [];
    return d.items.map((item) => ({ bucket: this.bucketOf(item), value: item.failureCount }));
  });

  protected readonly previousFailureItems = computed<readonly BarChartItem[]>(() => {
    const d = this.data();
    if (!d || !this.showPrevious()) return [];
    return d.previousItems.map((item) => ({ bucket: this.bucketOf(item), value: item.failureCount }));
  });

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
    this.store.dispatch(
      ServiceDetailActions.setMetricsRangeCustom({ from: data.from, to: data.to }),
    );
  }

  private bucketOf(item: ServiceMetricsResponse): string {
    if (this.granularity() === 'hour' && item.bucket) return item.bucket;
    return item.date;
  }
}