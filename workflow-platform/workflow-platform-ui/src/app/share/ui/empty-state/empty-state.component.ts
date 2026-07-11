import { Component, ChangeDetectionStrategy, input } from "@angular/core";
import { TranslatePipe } from "@ngx-translate/core";

@Component({
  selector: "app-empty-state",
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="empty">
      <div class="icon">ðŸ“¦</div>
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
    .icon { font-size: 48px; margin-bottom: 12px; opacity: 0.5; }
    .title { font-size: 16px; font-weight: 600; color: #374151; margin: 0 0 4px; }
    .message { font-size: 14px; color: #6b7280; margin: 0 0 16px; }
  `]
})
export class EmptyStateComponent {
  readonly title = input<string>("");
  readonly message = input<string>("");
}