import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import type { FailureSeverity } from '../models';

@Component({
  selector: 'app-severity-badge',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span class="severity" [class]="'severity--' + keyLower()">
      <span class="severity__dot"></span>
      {{ 'selfhealing.severity.' + keyLower() | translate }}
    </span>
  `,
  styles: [
    `
      .severity {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        padding: 3px 9px 3px 8px;
        border-radius: var(--radius-pill);
        font-size: var(--text-xs);
        font-weight: var(--weight-semibold);
        line-height: 1.4;
        white-space: nowrap;
      }
      .severity__dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: currentColor;
        flex-shrink: 0;
      }
      .severity--low {
        background: var(--color-success-soft);
        color: var(--color-success);
      }
      .severity--medium {
        background: var(--color-info-soft);
        color: var(--color-info);
      }
      .severity--high {
        background: var(--color-warning-soft);
        color: var(--color-warning);
      }
      .severity--critical {
        background: var(--color-danger-soft);
        color: var(--color-danger);
      }
    `,
  ],
})
export class SeverityBadgeComponent {
  readonly severity = input.required<FailureSeverity>();

  protected readonly keyLower = computed(() => this.severity().toLowerCase());
}
