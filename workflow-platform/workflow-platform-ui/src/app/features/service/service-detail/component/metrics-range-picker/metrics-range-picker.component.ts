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
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="range-picker" [class.range-picker--disabled]="disabled()">
      <div class="range-picker__presets" role="group" aria-label="Khoảng thời gian">
        @for (p of presets; track p) {
          <button
            type="button"
            class="chip"
            [class.chip--active]="preset() === p"
            [disabled]="disabled()"
            [attr.aria-pressed]="preset() === p"
            (click)="onSelectPreset(p)">
            {{ presetLabelKey(p) | translate }}
          </button>
        }
      </div>

      @if (customPanelOpen()) {
        <div class="range-picker__custom">
          <div class="custom-field">
            <label class="custom-field__label" for="metrics-from">
              {{ 'service.metrics.custom.from' | translate }}
            </label>
            <input
              id="metrics-from"
              type="date"
              class="custom-field__input"
              [value]="customFromDate()"
              (input)="onCustomFromChange($any($event.target).value)" />
          </div>

          <div class="custom-field">
            <label class="custom-field__label" for="metrics-to">
              {{ 'service.metrics.custom.to' | translate }}
            </label>
            <input
              id="metrics-to"
              type="date"
              class="custom-field__input"
              [value]="customToDate()"
              (input)="onCustomToChange($any($event.target).value)" />
          </div>

          @if (customError(); as err) {
            <div class="custom-error">{{ err }}</div>
          }

          <div class="custom-actions">
            <button type="button" class="btn btn--secondary btn--sm" (click)="closeCustomPanel()">
              {{ 'common.actions.cancel' | translate }}
            </button>
            <button type="button" class="btn btn--primary btn--sm" (click)="applyCustomRange()">
              {{ 'common.actions.confirm' | translate }}
            </button>
          </div>
        </div>
      }

      <div class="range-picker__meta">
        <span class="range-label" [title]="rangeLabel()">{{ rangeLabel() }}</span>

        <div class="granularity-group">
          <label class="granularity-label" for="metrics-granularity">
            {{ 'service.metrics.granularity.label' | translate }}
          </label>
          <select
            id="metrics-granularity"
            class="granularity-select"
            [value]="granularity()"
            [disabled]="disabled()"
            (change)="onGranularityChange($any($event.target).value)">
            <option value="auto">
              {{ 'service.metrics.granularity.auto' | translate }}
              @if (granularity() === 'auto' && resolvedGranularity()) {
                · {{ granularityLabelKey() | translate }}
              }
            </option>
            <option value="hour">{{ 'service.metrics.granularity.hour' | translate }}</option>
            <option value="day">{{ 'service.metrics.granularity.day' | translate }}</option>
            <option value="week">{{ 'service.metrics.granularity.week' | translate }}</option>
            <option value="month">{{ 'service.metrics.granularity.month' | translate }}</option>
          </select>
        </div>

        <button
          type="button"
          class="compare-toggle"
          [class.compare-toggle--active]="comparePrevious()"
          [disabled]="disabled()"
          [attr.aria-pressed]="comparePrevious()"
          (click)="onCompareToggle()"
          [title]="'service.metrics.compare.tooltip' | translate">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"
               stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M3 3v18h18" />
            <path d="M7 14l4-4 4 4 5-6" />
          </svg>
          <span>{{ 'service.metrics.compare.label' | translate }}</span>
        </button>
      </div>
    </div>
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
      --surface-hover: #f3f5f8;
      --danger:        #b91c1c;
      --danger-soft:   #fee2e2;
      --danger-border: #f0caca;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      --easing:       cubic-bezier(0.16, 1, 0.3, 1);
      display: block;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .range-picker {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 12px;
      padding: 16px 20px;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 16px;
      position: relative;
    }

    .range-picker--disabled { opacity: 0.6; pointer-events: none; }

    .range-picker__presets {
      display: inline-flex;
      gap: 4px;
      padding: 3px;
      background: var(--surface-soft);
      border-radius: 7px;
    }

    .chip {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      min-height: 30px;
      padding: 4px 12px;
      border: 0;
      border-radius: 4px;
      background: transparent;
      font-family: var(--font-sans);
      font-size: 12px;
      font-weight: 500;
      color: var(--muted);
      white-space: nowrap;
      cursor: pointer;
      transition: background 120ms var(--easing), color 120ms var(--easing);
    }

    .chip:hover:not(:disabled):not(.chip--active) {
      background: var(--surface);
      color: var(--ink);
    }

    .chip--active {
      background: var(--ink-strong);
      color: #ffffff;
      font-weight: 500;
    }

    .chip:focus-visible {
      outline: 2px solid var(--accent-ink);
      outline-offset: 2px;
    }

    .chip:disabled { cursor: not-allowed; opacity: 0.5; }

    .range-picker__custom {
      position: absolute;
      top: calc(100% + 6px);
      left: 20px;
      z-index: 100;
      display: flex;
      flex-direction: column;
      gap: 12px;
      min-width: 280px;
      padding: 16px;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 12px;
      box-shadow: 0 12px 32px rgba(21, 36, 59, 0.08);
      animation: custom-in 150ms var(--easing);
    }

    @keyframes custom-in {
      from { opacity: 0; transform: translateY(-4px); }
      to   { opacity: 1; transform: translateY(0); }
    }

    .custom-field { display: flex; flex-direction: column; gap: 6px; }

    .custom-field__label {
      font-size: 11px;
      font-weight: 500;
      color: var(--ink);
      line-height: 1.7;
    }

    .custom-field__input {
      width: 100%;
      height: 40px;
      padding: 0 12px;
      border: 1px solid var(--line);
      border-radius: 7px;
      background: var(--surface);
      font-family: var(--font-sans);
      font-size: 12px;
      color: var(--ink);
      outline: none;
      transition: border-color 120ms var(--easing), box-shadow 120ms var(--easing);
    }

    .custom-field__input:focus {
      border-color: #334b6b;
      box-shadow: 0 0 0 3px rgba(51, 75, 107, 0.1);
    }

    .custom-error {
      padding: 8px 10px;
      background: var(--danger-soft);
      border: 1px solid var(--danger-border);
      border-radius: 7px;
      color: var(--danger);
      font-size: 11px;
      line-height: 1.7;
    }

    .custom-actions {
      display: flex;
      justify-content: flex-end;
      gap: 8px;
      padding-top: 4px;
    }

    .range-picker__meta {
      display: flex;
      align-items: center;
      gap: 12px;
      flex-wrap: wrap;
      margin-left: auto;
    }

    .range-label {
      font-size: 12px;
      color: var(--muted);
      font-family: var(--font-sans);
      white-space: nowrap;
      font-variant-numeric: tabular-nums;
    }

    .granularity-group { display: inline-flex; align-items: center; gap: 6px; }

    .granularity-label {
      font-size: 11px;
      color: var(--muted);
      white-space: nowrap;
      line-height: 1.7;
    }

    .granularity-select {
      height: 32px;
      padding: 0 28px 0 10px;
      border: 1px solid var(--line);
      border-radius: 7px;
      background: var(--surface);
      font-family: var(--font-sans);
      font-size: 11px;
      color: var(--ink);
      cursor: pointer;
      outline: none;
      appearance: none;
      background-image:
        linear-gradient(45deg, transparent 50%, var(--muted) 50%),
        linear-gradient(135deg, var(--muted) 50%, transparent 50%);
      background-position:
        calc(100% - 14px) 50%,
        calc(100% - 9px) 50%;
      background-size: 4px 4px;
      background-repeat: no-repeat;
      transition: border-color 120ms var(--easing), box-shadow 120ms var(--easing);
    }

    .granularity-select:focus {
      border-color: #334b6b;
      box-shadow: 0 0 0 3px rgba(51, 75, 107, 0.1);
    }

    .compare-toggle {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      height: 32px;
      padding: 0 12px;
      border: 1px solid var(--line);
      border-radius: 7px;
      background: var(--surface);
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      color: var(--ink);
      white-space: nowrap;
      cursor: pointer;
      transition: background 120ms var(--easing), border-color 120ms var(--easing);
    }

    .compare-toggle svg { width: 14px; height: 14px; flex-shrink: 0; }

    .compare-toggle:hover:not(:disabled):not(.compare-toggle--active) {
      background: var(--surface-soft);
      border-color: #a8b4c4;
    }

    .compare-toggle--active {
      background: var(--ink-strong);
      border-color: var(--ink-strong);
      color: #ffffff;
    }

    .compare-toggle:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 2px; }
    .compare-toggle:disabled { cursor: not-allowed; opacity: 0.5; }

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
      transition: all 120ms var(--easing);
    }

    .btn:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 2px; }
    .btn:disabled { opacity: 0.5; cursor: not-allowed; }

    .btn--primary {
      background: var(--ink-strong);
      color: #ffffff;
    }
    .btn--primary:hover:not(:disabled) { background: var(--ink-dark); }

    .btn--secondary {
      background: var(--surface);
      color: var(--ink);
      border-color: var(--line);
    }
    .btn--secondary:hover:not(:disabled) {
      background: var(--surface-soft);
      border-color: #a8b4c4;
    }

    @media (max-width: 768px) {
      .range-picker { flex-direction: column; align-items: stretch; }
      .range-picker__presets { overflow-x: auto; }
      .range-picker__meta { margin-left: 0; justify-content: space-between; }
      .range-picker__custom { left: 0; right: 0; min-width: auto; }
    }
  `],
})
export class MetricsRangePickerComponent {
  readonly preset = input.required<MetricsPreset>();
  readonly from = input.required<string>();
  readonly to = input.required<string>();
  readonly granularity = input.required<MetricsGranularityInput>();
  readonly comparePrevious = input<boolean>(false);
  readonly resolvedGranularity = input<MetricsGranularity | null>(null);
  readonly disabled = input<boolean>(false);

  readonly presetChange = output<{ preset: MetricsPreset; from: string; to: string }>();
  readonly customRangeChange = output<{ from: string; to: string }>();
  readonly granularityChange = output<MetricsGranularityInput>();
  readonly compareChange = output<boolean>();

  protected readonly presets = METRICS_PRESETS;
  protected readonly customPanelOpen = signal(false);
  protected readonly customFromDate = signal<string>('');
  protected readonly customToDate = signal<string>('');
  protected readonly customError = signal<string | null>(null);

  protected readonly rangeLabel = computed(() => {
    const from = this.from();
    const to = this.to();
    if (!from || !to) return '';
    return formatRangeLabel(from, to);
  });

  protected readonly granularityLabelKey = computed(() => {
    const userChoice = this.granularity();
    if (userChoice !== 'auto') return `service.metrics.granularity.${userChoice}`;
    const resolved = this.resolvedGranularity();
    return resolved ? `service.metrics.granularity.${resolved}` : 'service.metrics.granularity.auto';
  });

  protected readonly suggestedGranularity = computed<MetricsGranularityInput>(() => {
    const from = this.from();
    const to = this.to();
    if (!from || !to) return 'auto';
    return suggestGranularity(from, to);
  });

  constructor() {
    effect(() => {
      const from = this.from();
      const to = this.to();
      this.customFromDate.set(toDateInputValue(from));
      this.customToDate.set(toDateInputValue(to));
    });
  }

  protected onSelectPreset(preset: MetricsPreset): void {
    if (this.disabled() || preset === this.preset()) {
      if (preset === 'custom') this.openCustomPanel();
      return;
    }
    if (preset === 'custom') { this.openCustomPanel(); return; }
    const range = resolveRangeForPreset(preset);
    this.customPanelOpen.set(false);
    this.customError.set(null);
    this.presetChange.emit({ preset, from: range.from, to: range.to });
  }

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
    const fromIso = toIsoInstant(fromDate, 'start');
    const toIso = toIsoInstant(toDate, 'end');
    const error = validateCustomRange(fromIso, toIso);
    if (error) { this.customError.set(error); return; }
    this.customError.set(null);
    this.customPanelOpen.set(false);
    this.customRangeChange.emit({ from: fromIso, to: toIso });
  }

  protected onGranularityChange(value: string): void {
    if (this.disabled()) return;
    const normalized = value as MetricsGranularityInput;
    if (normalized !== this.granularity()) this.granularityChange.emit(normalized);
  }

  protected onCompareToggle(): void {
    if (this.disabled()) return;
    this.compareChange.emit(!this.comparePrevious());
  }

  protected presetLabelKey(preset: MetricsPreset): string {
    return `service.metrics.preset.${preset}`;
  }
}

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

function toIsoInstant(dateValue: string, boundary: 'start' | 'end'): string {
  if (!dateValue) return '';
  const parts = dateValue.split('-');
  if (parts.length !== 3) return '';
  const y = Number(parts[0]);
  const m = Number(parts[1]);
  const d = Number(parts[2]);
  if (!Number.isFinite(y) || !Number.isFinite(m) || !Number.isFinite(d)) return '';
  const date = boundary === 'start'
    ? new Date(Date.UTC(y, m - 1, d, 0, 0, 0, 0))
    : new Date(Date.UTC(y, m - 1, d, 23, 59, 59, 999));
  return date.toISOString();
}