import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';

@Component({
  selector: 'app-ai-badge',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span class="ai-badge" [attr.title]="tooltipText()">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
        <path d="M12 3l1.9 5.7L19.6 10l-5.7 1.9L12 17.6l-1.9-5.7L4.4 10l5.7-1.3L12 3z" />
      </svg>
      <span class="ai-badge__label">{{ labelKey() | translate }}</span>
    </span>
  `,
  styles: [
    `
      .ai-badge {
        display: inline-flex;
        align-items: center;
        gap: 4px;
        padding: 2px 8px 2px 6px;
        border-radius: var(--radius-pill);
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        border: 1px solid var(--color-primary-border);
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        letter-spacing: 0.02em;
        line-height: 1.4;
        white-space: nowrap;
        cursor: help;
      }
      .ai-badge svg {
        width: 11px;
        height: 11px;
        flex-shrink: 0;
      }
      .ai-badge__label {
        text-transform: uppercase;
      }
    `,
  ],
})
export class AiBadgeComponent {
  private readonly translate = inject(TranslateService);

  readonly labelKey = input<string>('selfhealing.common.aiBadge');
  readonly tooltipKey = input<string>('selfhealing.common.aiTooltip');

  protected readonly tooltipText = computed(() => this.translate.instant(this.tooltipKey()));
}
