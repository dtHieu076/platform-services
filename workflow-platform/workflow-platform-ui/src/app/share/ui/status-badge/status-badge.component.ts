import { Component, ChangeDetectionStrategy, input } from '@angular/core';

export type StatusVariant = 'success' | 'warning' | 'danger' | 'info' | 'neutral';

@Component({
  selector: 'app-status-badge',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span class="badge" [class]="'badge-' + variant()">
      <span class="badge__dot" aria-hidden="true"></span>
      <ng-content />
    </span>
  `,
  styles: [
    `
      :host {
        display: inline-flex;
        font-family: 'Be Vietnam Pro', sans-serif;
        --success: #047857;
        --warning: #92400e;
        --danger: #b91c1c;
        --info: #14284b;
        --muted: #637083;
      }

      .badge {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        padding: 0;
        background: transparent;
        font-size: 11px;
        font-weight: 500;
        line-height: 1.4;
        white-space: nowrap;
      }

      .badge__dot {
        width: 5px;
        height: 5px;
        border-radius: 50%;
        background: currentColor;
        flex-shrink: 0;
      }

      .badge-success {
        color: var(--success);
      }
      .badge-warning {
        color: var(--warning);
      }
      .badge-danger {
        color: var(--danger);
      }
      .badge-info {
        color: var(--info);
      }
      .badge-neutral {
        color: var(--muted);
      }
    `,
  ],
})
export class StatusBadgeComponent {
  readonly variant = input<StatusVariant>('neutral');
}
