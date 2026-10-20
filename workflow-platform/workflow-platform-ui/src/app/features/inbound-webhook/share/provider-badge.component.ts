import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { providerLabel } from './provider-presets';

/**
 * Badge hiển thị provider theo DESIGN_SYSTEM.md §8.3 (dot + text, neutral).
 *
 * Không tô màu theo hãng — mọi provider dùng chung neutral. Điều này
 * tránh ấn tượng "PayOS = xanh dương, Stripe = tím", và giữ badge scale
 * được với provider mới.
 */
@Component({
  selector: 'app-provider-badge',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span class="status-pill status-pill--neutral">
      <span class="status-pill__dot"></span>
      {{ label() }}
    </span>
  `,
  styles: [
    `
      .status-pill {
        display: inline-flex;
        align-items: center;
        gap: var(--space-3);
        padding: 3px 9px 3px 8px;
        border-radius: var(--radius-pill);
        font-size: var(--text-xs);
        font-weight: var(--weight-semibold);
        line-height: 1.4;
        white-space: nowrap;
      }
      .status-pill__dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: currentColor;
        flex-shrink: 0;
      }
      .status-pill--neutral {
        background: var(--color-gray-100);
        color: var(--color-gray-600);
      }
    `,
  ],
})
export class ProviderBadgeComponent {
  readonly provider = input<string | null | undefined>(null);
  protected readonly label = computed(() => providerLabel(this.provider()));
}
