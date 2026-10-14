import { ChangeDetectionStrategy, Component, computed, effect, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

import {
  MetricsGranularity,
  MetricsGranularityInput,
  MetricsPreset,
  METRICS_PRESETS,
} from '../../../models/metricsGranularity';
import {
  formatRangeLabel,
  resolveRangeForPreset,
  suggestGranularity,
  validateCustomRange,
} from '../../utils/metrics-range.util';

export interface RangePickerValue {
  readonly preset: MetricsPreset;
  readonly from: string;
  readonly to: string;
  readonly granularity: MetricsGranularityInput;
  readonly comparePrevious: boolean;
}

@Component({
  selector: 'app-metrics-range-picker',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslatePipe],
  templateUrl: './metrics-range-picker.component.html',
  styleUrl: './metrics-range-picker.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MetricsRangePickerComponent {
  // ============================================================
  // INPUTS
  // ============================================================

  readonly preset = input.required<MetricsPreset>();
  readonly from = input.required<string>();
  readonly to = input.required<string>();
  readonly granularity = input.required<MetricsGranularityInput>();
  readonly comparePrevious = input<boolean>(false);
  /** Granularity thực tế backend đã dùng — hiển thị khi user để 'auto'. */
  readonly resolvedGranularity = input<MetricsGranularity | null>(null);
  readonly disabled = input<boolean>(false);

  // ============================================================
  // OUTPUTS
  // ============================================================

  readonly presetChange = output<{
    preset: MetricsPreset;
    from: string;
    to: string;
  }>();

  readonly customRangeChange = output<{ from: string; to: string }>();

  readonly granularityChange = output<MetricsGranularityInput>();

  readonly compareChange = output<boolean>();

  // ============================================================
  // LOCAL UI STATE
  // ============================================================

  protected readonly presets = METRICS_PRESETS;

  protected readonly customPanelOpen = signal(false);

  /** Input dạng `YYYY-MM-DD` cho `<input type="date">`. */
  protected readonly customFromDate = signal<string>('');
  protected readonly customToDate = signal<string>('');

  protected readonly customError = signal<string | null>(null);

  // ============================================================
  // COMPUTED
  // ============================================================

  protected readonly rangeLabel = computed(() => {
    const from = this.from();
    const to = this.to();
    if (!from || !to) return '';
    return formatRangeLabel(from, to);
  });

  /**
   * Nhãn hiển thị cho granularity badge.
   * - Nếu user chọn 'auto' → hiển thị granularity thực tế backend đã dùng.
   * - Nếu user chọn cụ thể → hiển thị lựa chọn của user.
   */
  protected readonly granularityLabelKey = computed(() => {
    const userChoice = this.granularity();
    if (userChoice !== 'auto') {
      return `service.metrics.granularity.${userChoice}`;
    }
    const resolved = this.resolvedGranularity();
    return resolved ? `service.metrics.granularity.${resolved}` : 'service.metrics.granularity.auto';
  });

  protected readonly suggestedGranularity = computed<MetricsGranularityInput>(() => {
    const from = this.from();
    const to = this.to();
    if (!from || !to) return 'auto';
    return suggestGranularity(from, to);
  });

  // ============================================================
  // CONSTRUCTOR
  // ============================================================

  constructor() {
    // Sync custom date inputs khi from/to thay đổi từ bên ngoài.
    effect(() => {
      const from = this.from();
      const to = this.to();
      this.customFromDate.set(toDateInputValue(from));
      this.customToDate.set(toDateInputValue(to));
    });
  }

  // ============================================================
  // HANDLERS — PRESET
  // ============================================================

  protected onSelectPreset(preset: MetricsPreset): void {
    if (this.disabled() || preset === this.preset()) {
      // Nếu đang chọn preset khác mà click lại chính nó → không làm gì.
      if (preset === 'custom') {
        this.openCustomPanel();
      }
      return;
    }

    if (preset === 'custom') {
      this.openCustomPanel();
      return;
    }

    const range = resolveRangeForPreset(preset);
    this.customPanelOpen.set(false);
    this.customError.set(null);
    this.presetChange.emit({ preset, from: range.from, to: range.to });
  }

  // ============================================================
  // HANDLERS — CUSTOM
  // ============================================================

  protected openCustomPanel(): void {
    if (this.disabled()) return;
    this.customPanelOpen.set(true);
  }

  protected closeCustomPanel(): void {
    this.customPanelOpen.set(false);
    this.customError.set(null);
  }

  protected onCustomFromChange(value: string): void {
    this.customFromDate.set(value);
    this.customError.set(null);
  }

  protected onCustomToChange(value: string): void {
    this.customToDate.set(value);
    this.customError.set(null);
  }

  protected applyCustomRange(): void {
    const fromDate = this.customFromDate();
    const toDate = this.customToDate();

    // Date input trả về `YYYY-MM-DD` → chuyển sang ISO instant.
    const fromIso = toIsoInstant(fromDate, 'start');
    const toIso = toIsoInstant(toDate, 'end');

    const error = validateCustomRange(fromIso, toIso);
    if (error) {
      this.customError.set(error);
      return;
    }

    this.customError.set(null);
    this.customPanelOpen.set(false);
    this.customRangeChange.emit({ from: fromIso, to: toIso });
  }

  // ============================================================
  // HANDLERS — GRANULARITY
  // ============================================================

  protected onGranularityChange(value: string): void {
    if (this.disabled()) return;
    const normalized = value as MetricsGranularityInput;
    if (normalized !== this.granularity()) {
      this.granularityChange.emit(normalized);
    }
  }

  // ============================================================
  // HANDLERS — COMPARE
  // ============================================================

  protected onCompareToggle(): void {
    if (this.disabled()) return;
    this.compareChange.emit(!this.comparePrevious());
  }

  // ============================================================
  // TEMPLATE HELPERS
  // ============================================================

  protected presetLabelKey(preset: MetricsPreset): string {
    return `service.metrics.preset.${preset}`;
  }

  protected isCustomActive(): boolean {
    return this.preset() === 'custom';
  }
}

// ============================================================
// PRIVATE HELPERS
// ============================================================

/**
 * Chuyển ISO instant → giá trị cho `<input type="date">` (`YYYY-MM-DD`).
 * Dùng UTC để khớp với backend (LocalDate.ofInstant(..., UTC)).
 */
function toDateInputValue(iso: string | null | undefined): string {
  if (!iso) return '';
  const ms = Date.parse(iso);
  if (!Number.isFinite(ms)) return '';
  const d = new Date(ms);
  const yyyy = d.getUTCFullYear();
  const mm = String(d.getUTCMonth() + 1).padStart(2, '0');
  const dd = String(d.getUTCDate()).padStart(2, '0');
  return `${yyyy}-${mm}-${dd}`;
}

/**
 * Chuyển `YYYY-MM-DD` thành ISO instant.
 * - start: 00:00:00 UTC
 * - end  : 23:59:59.999 UTC
 */
function toIsoInstant(dateValue: string, boundary: 'start' | 'end'): string {
  if (!dateValue) return '';
  const parts = dateValue.split('-');
  if (parts.length !== 3) return '';
  const y = Number(parts[0]);
  const m = Number(parts[1]);
  const d = Number(parts[2]);
  if (!Number.isFinite(y) || !Number.isFinite(m) || !Number.isFinite(d)) {
    return '';
  }
  const date =
    boundary === 'start'
      ? new Date(Date.UTC(y, m - 1, d, 0, 0, 0, 0))
      : new Date(Date.UTC(y, m - 1, d, 23, 59, 59, 999));
  return date.toISOString();
}
