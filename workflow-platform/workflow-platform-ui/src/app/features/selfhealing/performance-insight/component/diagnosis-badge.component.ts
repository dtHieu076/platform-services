import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import type { DiagnosisType } from '../../models';

const KEY_MAP: Record<DiagnosisType, string> = {
  RESOURCE_CONTENTION: 'selfhealing.performance.diagnosis.resourceContention',
  LOGIC_REGRESSION: 'selfhealing.performance.diagnosis.logicRegression',
  CONFIG_MISMATCH: 'selfhealing.performance.diagnosis.configMismatch',
  CAPACITY_SHORTAGE: 'selfhealing.performance.diagnosis.capacityShortage',
  TRAFFIC_SHIFT: 'selfhealing.performance.diagnosis.trafficShift',
  DEGRADING_TREND: 'selfhealing.performance.diagnosis.degradingTrend',
  IDLE_WORKER: 'selfhealing.performance.diagnosis.idleWorker',
  UNUSED_ELEMENT: 'selfhealing.performance.diagnosis.unusedElement',
  UNKNOWN: 'selfhealing.performance.diagnosis.unknown',
};

@Component({
  selector: 'app-diagnosis-badge',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span class="diagnosis" [class]="'diagnosis--' + toneLower()">
      <span class="diagnosis__dot" aria-hidden="true"></span>
      <span class="diagnosis__label">{{ key() | translate }}</span>
    </span>
  `,
  styles: [
    `
      .diagnosis {
        display: inline-flex;
        align-items: center;
        gap: var(--space-3);
        padding: 0;
        background: transparent;
        font-family: var(--font-sans);
        font-size: var(--text-sm);
        font-weight: var(--weight-medium);
        line-height: var(--leading-relaxed);
        white-space: nowrap;
        color: var(--muted);
      }
      .diagnosis__dot {
        width: 5px;
        height: 5px;
        border-radius: 50%;
        background: currentColor;
        flex-shrink: 0;
      }
      .diagnosis--resourcecontention {
        color: var(--warning);
      }
      .diagnosis--logicregression {
        color: var(--danger);
      }
      .diagnosis--configmismatch {
        color: var(--warning);
      }
      .diagnosis--capacityshortage {
        color: var(--danger);
      }
      .diagnosis--trafficshift,
      .diagnosis--unknown {
        color: var(--muted);
      }
      .diagnosis--degradingtrend {
        color: var(--warning);
      }
      .diagnosis--idleworker {
        color: var(--muted);
      }
      .diagnosis--unusedelement {
        color: var(--muted);
      }
    `,
  ],
})
export class DiagnosisBadgeComponent {
  readonly diagnosis = input.required<DiagnosisType>();

  protected readonly key = computed(() => KEY_MAP[this.diagnosis()] ?? KEY_MAP.UNKNOWN);
  protected readonly toneLower = computed(() => this.diagnosis().toLowerCase().replace(/_/g, ''));
}
