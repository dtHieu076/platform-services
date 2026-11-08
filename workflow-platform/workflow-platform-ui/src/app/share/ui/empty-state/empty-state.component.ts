import { Component, ChangeDetectionStrategy, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-empty-state',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="empty">
      <div class="empty__icon" aria-hidden="true">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" width="26" height="26">
          <path
            d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"></path>
          <polyline points="3.27 6.96 12 12.01 20.73 6.96"></polyline>
          <line x1="12" y1="22.08" x2="12" y2="12"></line>
        </svg>
      </div>
      <h3 class="empty__title">
        {{ title() || ('common.emptyState.defaultTitle' | translate) }}
      </h3>
      <p class="empty__message">
        {{ message() || ('common.emptyState.defaultMessage' | translate) }}
      </p>
      <ng-content />
    </div>
  `,
  styles: [
    `
      :host {
        display: block;
        --ink: #15243b;
        --muted: #637083;
        --surface-hover: #f3f5f8;
        --font-sans: 'Be Vietnam Pro', sans-serif;
        --font-display: 'Playfair Display', 'Lora', Georgia, serif;
      }

      .empty {
        display: flex;
        flex-direction: column;
        align-items: center;
        padding: 48px 20px;
        text-align: center;
        font-family: var(--font-sans);
      }

      .empty__icon {
        display: grid;
        place-items: center;
        width: 56px;
        height: 56px;
        border-radius: 12px;
        background: var(--surface-hover);
        color: var(--muted);
        margin-bottom: 14px;
      }

      .empty__title {
        margin: 0 0 4px;
        font-family: var(--font-display);
        font-size: 18px;
        font-weight: 500;
        line-height: 1.3;
        color: var(--ink);
      }

      .empty__message {
        margin: 0 0 16px;
        font-size: 13px;
        line-height: 1.7;
        color: var(--muted);
        max-width: 420px;
      }
    `,
  ],
})
export class EmptyStateComponent {
  readonly title = input<string>('');
  readonly message = input<string>('');
}
