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
      <span class="severity__dot" aria-hidden="true"></span>
      <span class="severity__label">{{ 'selfhealing.severity.' + keyLower() | translate }}</span>
    </span>
  `,
  styles: [
    `
      .severity {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        padding: 0;
        background: transparent;
        font-family: var(--font-sans);
        font-size: 12px;
        font-weight: 600;
        line-height: 1.4;
        white-space: nowrap;
        color: var(--muted);
      }
      .severity__dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: currentColor;
        flex-shrink: 0;
      }
      .severity--low {
        color: var(--success);
      }
      .severity--medium {
        color: var(--info);
      }
      .severity--high {
        color: var(--warning);
      }
      .severity--critical {
        color: var(--danger);
      }
    `,
  ],
})
export class SeverityBadgeComponent {
  readonly severity = input.required<FailureSeverity>();

  protected readonly keyLower = computed(() => this.severity().toLowerCase());
}
