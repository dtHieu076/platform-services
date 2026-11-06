import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

import type { FailureType } from '../models';

const PATHS: Record<FailureType, string> = {
  JOB_FAILED: 'M12 9v2m0 4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z',
  INCIDENT:
    'M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z',
  STUCK: 'M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z',
  WORKER_SILENT: 'M9.172 16.172a4 4 0 015.656 0M9 10h.01M15 10h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z',
};

@Component({
  selector: 'app-failure-type-icon',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span class="fti" [class]="'fti--' + keyLower()" [attr.title]="type()">
      <svg
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="2"
        stroke-linecap="round"
        stroke-linejoin="round"
        aria-hidden="true">
        <path [attr.d]="path()" />
      </svg>
    </span>
  `,
  styles: [
    `
      .fti {
        display: inline-grid;
        place-items: center;
        width: 28px;
        height: 28px;
        border-radius: var(--radius-md);
        flex-shrink: 0;
        background: var(--color-gray-100);
        color: var(--color-gray-600);
      }
      .fti svg {
        width: 15px;
        height: 15px;
      }
      .fti--job_failed {
        background: var(--color-danger-soft);
        color: var(--color-danger);
      }
      .fti--incident {
        background: var(--color-warning-soft);
        color: var(--color-warning);
      }
      .fti--stuck {
        background: var(--color-info-soft);
        color: var(--color-info);
      }
      .fti--worker_silent {
        background: var(--color-gray-100);
        color: var(--color-gray-700);
      }
    `,
  ],
})
export class FailureTypeIconComponent {
  readonly type = input.required<FailureType>();

  protected readonly path = computed(() => PATHS[this.type()]);
  protected readonly keyLower = computed(() => this.type().toLowerCase());
}
