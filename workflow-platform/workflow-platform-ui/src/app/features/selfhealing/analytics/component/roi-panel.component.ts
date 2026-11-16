import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import type { RoiOverview } from '../../models';

@Component({
  selector: 'app-roi-panel',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (!roi()) {
      <div class="empty">
        <h3>Chưa có dữ liệu ROI</h3>
        <p>Cần ít nhất một session agent hoàn thành để có số liệu.</p>
      </div>
    } @else {
      <div class="kpi-grid">
        <div class="kpi">
          <span class="kpi__label">Tổng incidents</span>
          <span class="kpi__value">{{ roi()!.totalSessions }}</span>
        </div>
        <div class="kpi kpi--success">
          <span class="kpi__label">Tự resolve thành công</span>
          <span class="kpi__value">{{ roi()!.completedSuccess }}</span>
          <span class="kpi__hint">{{ successPct() }}%</span>
        </div>
        <div class="kpi">
          <span class="kpi__label">Chuyển người xử lý</span>
          <span class="kpi__value">{{ roi()!.failed }}</span>
        </div>
        <div class="kpi kpi--accent">
          <span class="kpi__label">Giờ on-call tiết kiệm</span>
          <span class="kpi__value">{{ savedHours() }}h</span>
          <span class="kpi__hint">{{ roi()!.totalEstimatedMinutesSaved }} phút</span>
        </div>
        <div class="kpi">
          <span class="kpi__label">Human touches / incident</span>
          <span class="kpi__value">{{ roi()!.avgHumanTouchesPerIncident.toFixed(1) }}</span>
        </div>
      </div>

      @if (roi()!.trend.length > 0) {
        <section class="trend">
          <h3 class="trend__title">Xu hướng tiết kiệm theo tuần</h3>
          <div class="trend__bars">
            @for (p of roi()!.trend; track p.periodStart) {
              <div class="bar-wrap">
                <div class="bar" [style.height.%]="barHeight(p.savedMinutes)"></div>
                <span class="bar__label">{{ p.periodStart }}</span>
                <span class="bar__value">{{ p.savedMinutes }}m</span>
              </div>
            }
          </div>
        </section>
      }
    }
  `,
  styles: [
    `
      .empty {
        padding: 60px 24px;
        text-align: center;
        color: var(--color-gray-500);
      }
      .empty h3 {
        margin: 0 0 8px;
        color: var(--color-gray-800);
      }
      .kpi-grid {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
        gap: var(--space-4);
      }
      .kpi {
        display: flex;
        flex-direction: column;
        gap: 6px;
        padding: var(--space-5);
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-xl);
      }
      .kpi--success {
        border-color: var(--color-success-border);
      }
      .kpi--accent {
        border-color: var(--color-primary-border);
        background: var(--color-primary-soft);
      }
      .kpi__label {
        font-size: var(--text-xs);
        color: var(--color-gray-500);
      }
      .kpi__value {
        font-family: var(--font-mono);
        font-size: 24px;
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .kpi__hint {
        font-size: var(--text-xs);
        color: var(--color-gray-500);
      }
      .trend {
        margin-top: var(--space-6);
        padding: var(--space-5);
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-xl);
      }
      .trend__title {
        margin: 0 0 var(--space-4);
        font-size: var(--text-md);
        font-weight: var(--weight-bold);
      }
      .trend__bars {
        display: flex;
        gap: var(--space-3);
        align-items: flex-end;
        min-height: 160px;
      }
      .bar-wrap {
        flex: 1;
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: 4px;
        min-width: 0;
      }
      .bar {
        width: 100%;
        background: var(--color-primary);
        border-radius: var(--radius-sm);
        min-height: 4px;
        transition: height 300ms;
      }
      .bar__label {
        font-family: var(--font-mono);
        font-size: 10px;
        color: var(--color-gray-500);
        white-space: nowrap;
      }
      .bar__value {
        font-size: var(--text-2xs);
        color: var(--color-gray-700);
        font-weight: var(--weight-semibold);
      }
    `,
  ],
})
export class RoiPanelComponent {
  readonly roi = input<RoiOverview | null>(null);

  protected readonly savedHours = computed(() => {
    const r = this.roi();
    if (!r) return 0;
    return Math.round(r.totalEstimatedMinutesSaved / 60);
  });

  protected readonly successPct = computed(() => {
    const r = this.roi();
    if (!r || r.totalSessions === 0) return 0;
    return Math.round((r.completedSuccess / r.totalSessions) * 100);
  });

  protected barHeight(minutes: number): number {
    const max = Math.max(1, ...(this.roi()?.trend.map((p) => p.savedMinutes) ?? [1]));
    return Math.max(4, Math.round((minutes / max) * 100));
  }
}
