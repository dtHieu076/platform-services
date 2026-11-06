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
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <div class="panel__title-group">
          <h3 class="panel__title">Hiệu suất 7 ngày qua</h3>
          @if (metrics().length > 0) {
            <p class="panel__hint">{{ metrics()[0].date }} → {{ metrics()[metrics().length - 1].date }}</p>
          }
        </div>
      </header>

      <div class="panel__body">
        @if (loading()) {
          <div class="state-card state-card--loading">
            <div class="spinner"></div>
            <p>Đang tải metrics...</p>
          </div>
        } @else if (metrics().length === 0) {
          <div class="state-card state-card--empty">
            <p>Chưa có dữ liệu metrics. Hệ thống sẽ tổng hợp hàng ngày.</p>
          </div>
        } @else {
          <div class="summary-grid">
            <div class="summary-item">
              <span class="summary-label">Tổng job</span>
              <span class="summary-value">{{ summary().totalJobs | number }}</span>
            </div>
            <div class="summary-item summary-item--success">
              <span class="summary-label">Success rate</span>
              <span class="summary-value">{{ formatPct(summary().avgSuccessRate) }}</span>
            </div>
            <div class="summary-item">
              <span class="summary-label">P95 latency</span>
              <span class="summary-value">{{ summary().avgP95Ms !== null ? summary().avgP95Ms + ' ms' : '—' }}</span>
            </div>
            <div class="summary-item summary-item--danger">
              <span class="summary-label">Tổng lỗi</span>
              <span class="summary-value">{{ summary().totalFailures | number }}</span>
            </div>
          </div>

          <svg class="chart-svg"
               [attr.viewBox]="'0 0 ' + viewBoxWidth + ' ' + viewBoxHeight"
               preserveAspectRatio="none"
               role="img"
               aria-label="Biểu đồ success rate theo ngày">
            <line x1="0" y1="24" [attr.x2]="viewBoxWidth" y2="24" stroke="#e9edf2" stroke-dasharray="2 3" />
            <line x1="0" [attr.y1]="viewBoxHeight - 24" [attr.x2]="viewBoxWidth" [attr.y2]="viewBoxHeight - 24" stroke="#e9edf2" stroke-dasharray="2 3" />

            <polyline [attr.points]="polyline()" fill="none" stroke="#14284b" stroke-width="2" stroke-linejoin="round" stroke-linecap="round" />

            @for (p of ratePoints(); track p.date) {
              <circle [attr.cx]="p.x" [attr.cy]="p.y" r="3" fill="#14284b">
                <title>{{ p.date }} — {{ formatPct(p.rate) }}</title>
              </circle>
            }
          </svg>

          <p class="chart-hint">Đường: success rate (%). Đưa chuột lên điểm để xem chi tiết.</p>
        }
      </div>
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
      --success:       #047857;
      --danger:        #b91c1c;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      display: block;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .panel {
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 16px;
      overflow: hidden;
    }

    .panel__header {
      padding: 20px 24px;
      border-bottom: 1px solid var(--line-soft);
    }

    .panel__title-group { display: flex; flex-direction: column; gap: 4px; }

    .panel__title {
      margin: 0;
      font-size: 15px;
      font-weight: 500;
      line-height: 1.4;
      color: var(--ink);
    }

    .panel__hint {
      margin: 0;
      font-size: 11px;
      color: var(--muted);
      line-height: 1.7;
      font-variant-numeric: tabular-nums;
    }

    .panel__body { padding: 20px 24px; }

    .state-card { padding: 32px 20px; text-align: center; }
    .state-card p { margin: 0; font-size: 13px; color: var(--muted); line-height: 1.7; }
    .state-card--loading { display: flex; flex-direction: column; align-items: center; gap: 12px; }

    .spinner {
      width: 20px; height: 20px;
      border: 2px solid var(--line-soft);
      border-top-color: var(--ink-strong);
      border-radius: 50%;
      animation: spin 0.8s linear infinite;
    }
    @keyframes spin { to { transform: rotate(360deg); } }

    .summary-grid {
      display: grid;
      grid-template-columns: repeat(4, 1fr);
      gap: 12px;
      margin-bottom: 20px;
    }

    .summary-item {
      display: flex;
      flex-direction: column;
      gap: 4px;
      padding: 12px 14px;
      background: var(--surface-soft);
      border-radius: 7px;
    }

    .summary-item--success .summary-value { color: var(--success); }
    .summary-item--danger .summary-value { color: var(--danger); }

    .summary-label {
      font-size: 10px;
      font-weight: 500;
      color: var(--muted);
      text-transform: none;
      letter-spacing: 0;
      line-height: 1.7;
    }

    .summary-value {
      font-size: 15px;
      font-weight: 500;
      color: var(--ink);
      font-variant-numeric: tabular-nums;
      line-height: 1.3;
    }

    .chart-svg {
      width: 100%;
      height: 180px;
      display: block;
    }

    .chart-hint {
      margin: 8px 0 0;
      font-size: 11px;
      color: var(--muted);
      text-align: center;
      line-height: 1.7;
    }

    @media (max-width: 768px) {
      .summary-grid { grid-template-columns: repeat(2, 1fr); }
    }
  `],
})
export class ServiceMetricsChartComponent {
  readonly metrics = input.required<ServiceMetricsResponse[]>();
  readonly loading = input<boolean>(false);

  private readonly VIEWBOX_W = 700;
  private readonly VIEWBOX_H = 180;
  private readonly PADDING = 24;

  protected readonly viewBoxWidth = this.VIEWBOX_W;
  protected readonly viewBoxHeight = this.VIEWBOX_H;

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
    this.ratePoints().map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(' '),
  );

  protected readonly summary = computed(() => {
    const list = this.metrics();
    if (list.length === 0) {
      return { totalJobs: 0, avgSuccessRate: 0, avgP95Ms: null as number | null, totalFailures: 0 };
    }
    const totalJobs = list.reduce((acc, m) => acc + m.totalJobs, 0);
    const totalSuccess = list.reduce((acc, m) => acc + m.successCount, 0);
    const totalFailures = list.reduce((acc, m) => acc + m.failureCount, 0);
    const avgSuccessRate = totalJobs === 0 ? 0 : totalSuccess / totalJobs;
    const p95Values = list.map((m) => m.p95Ms).filter((v): v is number => v !== null);
    const avgP95Ms = p95Values.length === 0 ? null : Math.round(p95Values.reduce((a, b) => a + b, 0) / p95Values.length);
    return { totalJobs, avgSuccessRate, avgP95Ms, totalFailures };
  });

  protected formatPct(value: number): string {
    return `${(value * 100).toFixed(2)}%`;
  }
}