import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ServiceMetricsResponse } from '../../../models';

interface ChartPoint {
  readonly x: number;
  readonly y: number;
  readonly rate: number;
  readonly date: string;
}

@Component({
  selector: 'app-service-metrics-chart',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './service-metrics-chart.component.html',
  styleUrl: './service-metrics-chart.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ServiceMetricsChartComponent {
  readonly metrics = input.required<ServiceMetricsResponse[]>();
  readonly loading = input<boolean>(false);

  private readonly VIEWBOX_W = 700;
  private readonly VIEWBOX_H = 180;
  private readonly PADDING = 24;

  protected readonly viewBoxWidth = this.VIEWBOX_W;
  protected readonly viewBoxHeight = this.VIEWBOX_H;

  /** Polyline points cho success rate (%). */
  protected readonly ratePoints = computed<ChartPoint[]>(() => {
    const list = this.metrics();
    if (list.length === 0) return [];

    const w = this.VIEWBOX_W - this.PADDING * 2;
    const h = this.VIEWBOX_H - this.PADDING * 2;
    const step = list.length > 1 ? w / (list.length - 1) : 0;

    return list.map((m, i) => ({
      x: this.PADDING + i * step,
      y: this.PADDING + h - m.successRate * h,
      rate: m.successRate,
      date: m.date,
    }));
  });

  protected readonly polyline = computed(() =>
    this.ratePoints()
      .map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`)
      .join(' '),
  );

  /** Tổng hợp số liệu để hiển thị trên header. */
  protected readonly summary = computed(() => {
    const list = this.metrics();
    if (list.length === 0) {
      return {
        totalJobs: 0,
        avgSuccessRate: 0,
        avgP95Ms: null as number | null,
        totalFailures: 0,
      };
    }

    const totalJobs = list.reduce((acc, m) => acc + m.totalJobs, 0);
    const totalSuccess = list.reduce((acc, m) => acc + m.successCount, 0);
    const totalFailures = list.reduce((acc, m) => acc + m.failureCount, 0);
    const avgSuccessRate = totalJobs === 0 ? 0 : totalSuccess / totalJobs;

    const p95Values = list.map((m) => m.p95Ms).filter((v): v is number => v !== null);
    const avgP95Ms =
      p95Values.length === 0 ? null : Math.round(p95Values.reduce((a, b) => a + b, 0) / p95Values.length);

    return { totalJobs, avgSuccessRate, avgP95Ms, totalFailures };
  });

  protected formatPct(value: number): string {
    return `${(value * 100).toFixed(2)}%`;
  }
}
