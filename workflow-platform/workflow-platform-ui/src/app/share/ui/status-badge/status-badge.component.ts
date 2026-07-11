import { Component, ChangeDetectionStrategy, input } from "@angular/core";

export type StatusVariant = "success" | "warning" | "danger" | "info" | "neutral";

@Component({
  selector: "app-status-badge",
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<span class="badge" [class]="'badge-' + variant()"><ng-content /></span>`,
  styles: [`
    .badge {
      display: inline-flex; align-items: center; gap: 4px;
      padding: 2px 10px; border-radius: 999px;
      font-size: 12px; font-weight: 600;
    }
    .badge-success { background: #d1fae5; color: #065f46; }
    .badge-warning { background: #fef3c7; color: #92400e; }
    .badge-danger  { background: #fee2e2; color: #991b1b; }
    .badge-info    { background: #dbeafe; color: #1e40af; }
    .badge-neutral { background: #f3f4f6; color: #4b5563; }
  `]
})
export class StatusBadgeComponent {
  readonly variant = input<StatusVariant>("neutral");
}