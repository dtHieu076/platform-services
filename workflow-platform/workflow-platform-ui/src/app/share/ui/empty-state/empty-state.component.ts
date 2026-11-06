import { Component, ChangeDetectionStrategy, input } from "@angular/core";
import { TranslatePipe } from "@ngx-translate/core";

@Component({
  selector: "app-empty-state",
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="empty">
      <div class="icon">
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" width="48" height="48" aria-hidden="true">
    <path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"></path>
    <polyline points="3.27 6.96 12 12.01 20.73 6.96"></polyline>
    <line x1="12" y1="22.08" x2="12" y2="12"></line>
  </svg>
</div>
      <h3 class="title">
        {{ title() || ("common.emptyState.defaultTitle" | translate) }}
      </h3>
      @if (message()) {
        <p class="message">{{ message() }}</p>
      } @else {
        <p class="message">{{ "common.emptyState.defaultMessage" | translate }}</p>
      }
      <ng-content />
    </div>
  `,
  styles: [`
    .empty { display: flex; flex-direction: column; align-items: center; padding: 48px 20px; text-align: center; }
    .icon { 
  display: flex; 
  align-items: center; 
  justify-content: center; 
  margin-bottom: 12px; 
  color: var(--color-gray-400, #9ca3af); 
}
    .title { font-size: 16px; font-weight: 600; color: #374151; margin: 0 0 4px; }
    .message { font-size: 14px; color: #6b7280; margin: 0 0 16px; }
  `]
})
export class EmptyStateComponent {
  readonly title = input<string>("");
  readonly message = input<string>("");
}