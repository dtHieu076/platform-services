import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

@Component({
  selector: 'app-confidence-meter',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="cm" [class]="'cm--' + tone()">
      <div class="cm__bar">
        <div class="cm__fill" [style.width.%]="percent()"></div>
      </div>
      <span class="cm__value">{{ percent() }}%</span>
    </div>
  `,
  styles: [
    `
      .cm {
        display: flex;
        align-items: center;
        gap: 8px;
        min-width: 0;
      }
      .cm__bar {
        flex: 1;
        height: 5px;
        background: var(--line-soft);
        border-radius: var(--radius-pill);
        overflow: hidden;
        min-width: 60px;
      }
      .cm__fill {
        height: 100%;
        border-radius: inherit;
        transition: width 200ms var(--easing-standard);
      }
      .cm__value {
        font-family: var(--font-sans);
        font-size: var(--text-xs);
        font-weight: var(--weight-medium);
        font-variant-numeric: tabular-nums;
        min-width: 36px;
        text-align: right;
      }
      .cm--low .cm__fill {
        background: var(--danger);
      }
      .cm--low .cm__value {
        color: var(--danger);
      }
      .cm--medium .cm__fill {
        background: var(--warning);
      }
      .cm--medium .cm__value {
        color: var(--warning);
      }
      .cm--high .cm__fill {
        background: var(--success);
      }
      .cm--high .cm__value {
        color: var(--success);
      }
    `,
  ],
})
export class ConfidenceMeterComponent {
  readonly value = input.required<number>();

  protected readonly percent = computed(() => {
    const v = this.value();
    if (!Number.isFinite(v)) return 0;
    const clamped = Math.max(0, Math.min(1, v));
    return Math.round(clamped * 100);
  });

  protected readonly tone = computed<'low' | 'medium' | 'high'>(() => {
    const p = this.percent();
    if (p < 50) return 'low';
    if (p < 75) return 'medium';
    return 'high';
  });
}