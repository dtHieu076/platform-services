import { ChangeDetectionStrategy, Component } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-process-map-legend',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="legend">
      <span class="legend__title">{{ 'selfhealing.processMap.legend.title' | translate }}</span>
      <div class="legend__items">
        <span class="legend__item">
          <span class="swatch swatch-1"></span>
          {{ 'selfhealing.processMap.legend.low' | translate }}
        </span>
        <span class="legend__item">
          <span class="swatch swatch-2"></span>
          {{ 'selfhealing.processMap.legend.medium' | translate }}
        </span>
        <span class="legend__item">
          <span class="swatch swatch-3"></span>
          {{ 'selfhealing.processMap.legend.high' | translate }}
        </span>
        <span class="legend__item">
          <span class="swatch swatch-4"></span>
          {{ 'selfhealing.processMap.legend.critical' | translate }}
        </span>
      </div>
    </div>
  `,
  styles: [
    `
      .legend {
        display: flex;
        flex-direction: column;
        gap: 4px;
        padding: var(--space-3) var(--space-4);
        background: rgba(255, 255, 255, 0.95);
        border: 1px solid var(--color-gray-200);
        border-radius: var(--radius-md);
        box-shadow: var(--shadow-md);
        backdrop-filter: blur(4px);
      }
      .legend__title {
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }
      .legend__items {
        display: flex;
        flex-wrap: wrap;
        gap: var(--space-3);
        align-items: center;
      }
      .legend__item {
        display: inline-flex;
        align-items: center;
        gap: 4px;
        font-size: var(--text-xs);
        color: var(--color-gray-600);
      }
      .swatch {
        width: 12px;
        height: 12px;
        border-radius: var(--radius-xs);
        border: 1px solid rgba(0, 0, 0, 0.1);
      }
      .swatch-1 {
        background: #fef3c7;
        border-color: #fbbf24;
      }
      .swatch-2 {
        background: #fed7aa;
        border-color: #fb923c;
      }
      .swatch-3 {
        background: #fecaca;
        border-color: #f87171;
      }
      .swatch-4 {
        background: #fca5a5;
        border-color: #dc2626;
      }
    `,
  ],
})
export class ProcessMapLegendComponent {}
