import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { BpmnSeverity } from '../../../models';

@Component({
  selector: 'pd-severity-badge',
  standalone: true,
  template: `
    <span class="pd-severity-badge" [attr.data-severity]="severity()">
      <span class="pd-severity-badge__dot" aria-hidden="true"></span>
      <span>{{ label() }}</span>
    </span>
  `,
  styles: [
    `
      :host {
        display: inline-flex;
      }

      .pd-severity-badge {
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
      }

      .pd-severity-badge__dot {
        width: 5px;
        height: 5px;
        border-radius: 50%;
        background: currentColor;
        flex-shrink: 0;
      }

      .pd-severity-badge[data-severity='CRITICAL'] {
        color: var(--danger);
      }
      .pd-severity-badge[data-severity='HIGH'] {
        color: var(--accent-ink);
      }
      .pd-severity-badge[data-severity='MEDIUM'] {
        color: var(--warning);
      }
      .pd-severity-badge[data-severity='LOW'] {
        color: var(--muted);
      }
    `,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdSeverityBadgeComponent {
  readonly severity = input.required<BpmnSeverity>();

  protected readonly label = computed(() => {
    switch (this.severity()) {
      case 'CRITICAL':
        return 'Nghiêm trọng';
      case 'HIGH':
        return 'Cao';
      case 'MEDIUM':
        return 'Trung bình';
      case 'LOW':
        return 'Thấp';
    }
  });
}
