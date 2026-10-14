import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { CommonModule } from '@angular/common';

import {
  DeltaDisplay,
  formatCompactNumber,
  formatDelta,
  formatDurationMs,
  formatInteger,
  formatPercent,
} from '../../utils/metrics-formatter.util';
import { MiniSparklineComponent } from '../service-live-monitor/mini-sparkline/mini-sparkline.component';
import { TranslatePipe } from '@ngx-translate/core';

export type KpiValueFormat = 'integer' | 'compact' | 'percent' | 'duration-ms' | 'plain';

@Component({
  selector: 'app-metrics-kpi-card',
  standalone: true,
  imports: [CommonModule, TranslatePipe, MiniSparklineComponent],
  templateUrl: './metrics-kpi-card.component.html',
  styleUrl: './metrics-kpi-card.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MetricsKpiCardComponent {
  // ============================================================
  // INPUTS
  // ============================================================

  /** Nhãn i18n key hoặc text thuần — component không tự dịch. */
  readonly label = input.required<string>();
  readonly labelIsI18nKey = input<boolean>(true);

  /** Giá trị thô. */
  readonly value = input<number | null>(null);

  /** Cách format giá trị. */
  readonly format = input<KpiValueFormat>('integer');

  /** Chuỗi hiển thị thay thế khi value = null (mặc định "—"). */
  readonly emptyText = input<string>('—');

  /** Sparkline data (optional). */
  readonly sparkline = input<readonly number[]>([]);
  readonly sparklineColor = input<string>('#4f46e5');

  /** Delta % so với kỳ trước (optional). */
  readonly deltaPct = input<number | null>(null);
  /** true nếu metric giảm là tốt (latency). */
  readonly lowerIsBetter = input<boolean>(false);

  /** Theme màu của card (accent border + màu value). */
  readonly tone = input<'neutral' | 'success' | 'danger' | 'warning' | 'primary'>('neutral');

  /** Icon SVG path (Lucide). */
  readonly iconPath = input<string | null>(null);

  /** Subtitle hiển thị bên dưới value (optional). */
  readonly subtitle = input<string | null>(null);

  // ============================================================
  // COMPUTED
  // ============================================================

  protected readonly displayValue = computed<string>(() => {
    const v = this.value();
    if (v === null || v === undefined || !Number.isFinite(v)) {
      return this.emptyText();
    }

    switch (this.format()) {
      case 'integer':
        return formatInteger(v);
      case 'compact':
        return formatCompactNumber(v);
      case 'percent':
        return formatPercent(v);
      case 'duration-ms':
        return formatDurationMs(v);
      case 'plain':
        return String(v);
    }
  });

  protected readonly delta = computed<DeltaDisplay>(() => formatDelta(this.deltaPct(), this.lowerIsBetter()));

  protected readonly hasSparkline = computed(() => this.sparkline().length > 1);

  protected readonly hasDelta = computed(() => this.delta().direction !== 'unknown');

  protected readonly deltaClass = computed(() => {
    const d = this.delta();
    if (d.direction === 'unknown') return 'kpi-card__delta--unknown';
    return d.positive ? 'kpi-card__delta--good' : 'kpi-card__delta--bad';
  });

  protected readonly deltaIcon = computed<'up' | 'down' | 'flat'>(() => {
    const dir = this.delta().direction;
    if (dir === 'up') return 'up';
    if (dir === 'down') return 'down';
    return 'flat';
  });
}
