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
      <span class="status-pill__dot" aria-hidden="true"></span>
      <span class="status-pill__label">{{ key() | translate }}</span>
    </span>
  `,
  styles: [
    `
      .status-pill {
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
      .status-pill__dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: currentColor;
        flex-shrink: 0;
      }
      .status-pill--active {
        color: var(--success);
      }
      .status-pill--warning {
        color: var(--warning);
      }
      .status-pill--info {
        color: var(--info);
      }
      .status-pill--deleted {
        color: var(--danger);
      }
      .status-pill--neutral {
        color: var(--muted);
      }
    `,
  ],
})
export class FailureStatusPillComponent {
  readonly status = input.required<FailureStatus>();

  protected readonly variant = computed(() => VARIANT[this.status()]);
  protected readonly key = computed(() => KEY[this.status()]);
}
