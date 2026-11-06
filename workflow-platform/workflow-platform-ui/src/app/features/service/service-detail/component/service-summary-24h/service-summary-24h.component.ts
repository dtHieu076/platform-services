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
          <span class="card__value">{{ s.avgDurationMs != null ? (s.avgDurationMs | number: '1.0-0') + ' ms' : '—' }}</span>
          <span class="card__label">Avg time</span>
        </div>
      </section>
    }
  `,
  styles: [`
    :host {
      --ink:           #15243b;
      --ink-strong:    #14284b;
      --muted:         #637083;
      --line:          #dce2e9;
      --line-soft:     #e9edf2;
      --surface:       #ffffff;
      --surface-soft:  #f8fafc;
      --success:       #047857;
      --danger:        #b91c1c;
      --danger-soft:   #fee2e2;
      --danger-border: #f0caca;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      display: block;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .summary-24h {
      display: grid;
      grid-template-columns: repeat(4, 1fr);
      gap: 12px;
    }

    .card {
      display: flex;
      flex-direction: column;
      gap: 6px;
      padding: 16px 18px;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 12px;
      transition: border-color 150ms cubic-bezier(0.16, 1, 0.3, 1);
    }

    .card:hover { border-color: #a8b4c4; }

    .card--warn {
      border-color: var(--danger-border);
    }
    .card--warn .card__value { color: var(--danger); }

    .card--good {
      border-color: color-mix(in srgb, var(--success) 30%, var(--line));
    }
    .card--good .card__value { color: var(--success); }

    .card__value {
      font-family: var(--font-sans);
      font-size: 22px;
      font-weight: 500;
      line-height: 1.2;
      color: var(--ink);
      font-variant-numeric: tabular-nums;
    }

    .card__label {
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      line-height: 1.7;
      color: var(--muted);
      text-transform: none;
      letter-spacing: 0;
    }

    @media (max-width: 768px) {
      .summary-24h { grid-template-columns: repeat(2, 1fr); }
    }
  `],
})
export class ServiceSummary24hComponent {
  readonly summary = input<LiveStatsSummary24h | null>(null);
}