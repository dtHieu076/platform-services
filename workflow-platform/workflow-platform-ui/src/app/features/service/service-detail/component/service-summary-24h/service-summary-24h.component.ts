import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { LiveStatsSummary24h } from '../../../models';

@Component({
  selector: 'app-service-summary-24h',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (summary(); as s) {
      <section class="summary-24h">
        <div class="card">
          <span class="card__value">{{ s.completed | number }}</span>
          <span class="card__label">Completed · 24h</span>
        </div>
        <div class="card" [class.card--warn]="s.failed > 0">
          <span class="card__value">{{ s.failed | number }}</span>
          <span class="card__label">Failed · 24h</span>
        </div>
        <div class="card" [class.card--good]="s.successRate >= 0.99">
          <span class="card__value">{{ (s.successRate * 100).toFixed(2) }}%</span>
          <span class="card__label">Success rate</span>
        </div>
        <div class="card">
          <span class="card__value">
            {{ s.avgDurationMs != null ? (s.avgDurationMs | number: '1.0-0') + ' ms' : '—' }}
          </span>
          <span class="card__label">Avg time</span>
        </div>
      </section>
    }
  `,
  styles: [
    `
      .summary-24h {
        display: grid;
        grid-template-columns: repeat(4, 1fr);
        gap: 12px;
      }

      .card {
        background: #fff;
        border: 1px solid #e5e7eb;
        border-radius: 10px;
        padding: 14px 16px;
        display: flex;
        flex-direction: column;
        gap: 4px;

        &.card--warn {
          border-color: #fecaca;
          background: #fef2f2;
        }

        &.card--good {
          border-color: #bbf7d0;
          background: #f0fdf4;
        }
      }

      .card__value {
        font-size: 20px;
        font-weight: 700;
        color: #0f172a;
        font-variant-numeric: tabular-nums;
      }

      .card__label {
        font-size: 11px;
        color: #6b7280;
        text-transform: uppercase;
        letter-spacing: 0.05em;
      }

      @media (max-width: 768px) {
        .summary-24h {
          grid-template-columns: repeat(2, 1fr);
        }
      }
    `,
  ],
})
export class ServiceSummary24hComponent {
  readonly summary = input<LiveStatsSummary24h | null>(null);
}
