import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import type { FailureStatus } from '../models';

const VARIANT: Record<FailureStatus, string> = {
  DETECTED: 'neutral',
  INVESTIGATING: 'info',  
  AWAITING_APPROVAL: 'warning',
  REMEDIATING: 'info',
  VERIFYING: 'info',
  RESOLVED: 'active',
  ESCALATED: 'deleted',
};

const KEY: Record<FailureStatus, string> = {
  DETECTED: 'selfhealing.status.detected',
  INVESTIGATING: 'selfhealing.status.investigating', 
  AWAITING_APPROVAL: 'selfhealing.status.awaitingApproval',
  REMEDIATING: 'selfhealing.status.remediating',
  VERIFYING: 'selfhealing.status.verifying',
  RESOLVED: 'selfhealing.status.resolved',
  ESCALATED: 'selfhealing.status.escalated',
};

@Component({
  selector: 'app-failure-status-pill',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span class="status-pill" [class]="'status-pill--' + variant()">
      <span class="status-pill__dot"></span>
      {{ key() | translate }}
    </span>
  `,
  styles: [
    `
      .status-pill {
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
      .status-pill__dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: currentColor;
        flex-shrink: 0;
      }
      .status-pill--active {
        background: var(--color-success-soft);
        color: var(--color-success);
      }
      .status-pill--warning {
        background: var(--color-warning-soft);
        color: var(--color-warning);
      }
      .status-pill--info {
        background: var(--color-info-soft);
        color: var(--color-info);
      }
      .status-pill--deleted {
        background: var(--color-danger-soft);
        color: var(--color-danger);
      }
      .status-pill--neutral {
        background: var(--color-gray-100);
        color: var(--color-gray-600);
      }
    `,
  ],
})
export class FailureStatusPillComponent {
  readonly status = input.required<FailureStatus>();

  protected readonly variant = computed(() => VARIANT[this.status()]);
  protected readonly key = computed(() => KEY[this.status()]);
}
