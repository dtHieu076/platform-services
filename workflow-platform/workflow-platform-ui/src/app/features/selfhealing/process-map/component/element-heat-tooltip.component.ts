import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import type { ElementHeat } from '../process-map.service';

@Component({
  selector: 'app-element-heat-tooltip',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (heat()) {
      <div class="tooltip" [style.left.px]="x()" [style.top.px]="y()">
        <div class="tooltip__head">
          <code>{{ elementId() }}</code>
        </div>
        <div class="tooltip__row">
          <span class="tooltip__label">{{ 'selfhealing.processMap.tooltip.openFailures' | translate }}</span>
          <span class="tooltip__value" [class.tooltip__value--danger]="heat()!.openCount > 0">
            {{ heat()!.openCount }}
          </span>
        </div>
        <div class="tooltip__row">
          <span class="tooltip__label">{{ 'selfhealing.processMap.tooltip.totalFailures' | translate }}</span>
          <span class="tooltip__value">{{ heat()!.failureCount }}</span>
        </div>
        <div class="tooltip__row">
          <span class="tooltip__label">{{ 'selfhealing.processMap.tooltip.affectedInstances' | translate }}</span>
          <span class="tooltip__value">{{ heat()!.instanceCount }}</span>
        </div>
      </div>
    }
  `,
  styles: [
    `
      .tooltip {
        position: absolute;
        transform: translate(12px, 12px);
        background: rgba(17, 24, 39, 0.95);
        color: white;
        border-radius: var(--radius-md);
        padding: var(--space-3) var(--space-4);
        font-size: var(--text-xs);
        pointer-events: none;
        z-index: 999;
        min-width: 180px;
        box-shadow: var(--shadow-lg);
      }
      .tooltip__head {
        padding-bottom: 4px;
        margin-bottom: 4px;
        border-bottom: 1px solid rgba(255, 255, 255, 0.1);
      }
      .tooltip__head code {
        font-family: var(--font-mono);
        font-size: var(--text-2xs);
        color: #93c5fd;
      }
      .tooltip__row {
        display: flex;
        justify-content: space-between;
        gap: 8px;
        padding: 2px 0;
      }
      .tooltip__label {
        color: #9ca3af;
      }
      .tooltip__value {
        font-family: var(--font-mono);
        font-weight: var(--weight-bold);
      }
      .tooltip__value--danger {
        color: #fca5a5;
      }
    `,
  ],
})
export class ElementHeatTooltipComponent {
  readonly elementId = input<string | null>(null);
  readonly heat = input<ElementHeat | null>(null);
  readonly x = input(0);
  readonly y = input(0);
}
