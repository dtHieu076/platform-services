import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';

import type { ImpactSummary } from '../../models';

@Component({
  selector: 'app-impact-panel',
  standalone: true,
  imports: [TranslatePipe, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <h2 class="panel__title">{{ 'selfhealing.detail.impact.title' | translate }}</h2>
      </header>
      <div class="panel__body">
        <div class="stat-cards">
          <div class="stat-card">
            <span class="stat-card__icon">📦</span>
            <div class="stat-card__body">
              <span class="stat-card__value">{{ impact().affectedInstanceCount }}</span>
              <span class="stat-card__label">Instance ảnh hưởng</span>
            </div>
          </div>
          <div class="stat-card" [class.stat-card--danger]="impact().slaRiskCount > 0">
            <span class="stat-card__icon">⚠️</span>
            <div class="stat-card__body">
              <span class="stat-card__value">{{ impact().slaRiskCount }}</span>
              <span class="stat-card__label">Nguy cơ trễ SLA</span>
            </div>
          </div>
        </div>

        @if (impact().businessKeys.length > 0) {
          <div class="section">
            <h3 class="section__label">Mã đơn hàng / Business Keys</h3>
            <div class="key-chips">
              @for (k of visibleBusinessKeys(); track k) {
                <code class="key-chip">{{ k }}</code>
              }
            </div>
          </div>
        } @else if (impact().instanceIds.length > 0) {
          <!-- Fallback cho dữ liệu cũ không có business key -->
          <div class="section">
            <h3 class="section__label">Mã Instance (Chưa có mã đơn hàng)</h3>
            <ul class="instance-list">
              @for (id of visibleInstances(); track id) {
                <li>
                  <a [routerLink]="['/process-instances', id]" class="instance-link">
                    <code>{{ shortId(id) }}</code>
                    <span>→</span>
                  </a>
                </li>
              }
            </ul>
          </div>
        }
      </div>
    </section>
  `,
  styles: [
    `
      .panel {
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-xl);
        box-shadow: var(--shadow-sm);
        overflow: hidden;
      }
      .panel__header {
        padding: var(--space-5) var(--space-6);
        border-bottom: 1px solid var(--color-gray-100);
      }
      .panel__title {
        margin: 0;
        font-size: var(--text-md);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .panel__body {
        padding: var(--space-5) var(--space-6);
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
      }
      .stat-cards {
        display: grid;
        grid-template-columns: 1fr 1fr;
        gap: var(--space-3);
      }
      .stat-card {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        padding: var(--space-4);
        background: var(--color-gray-50);
        border: 1px solid var(--color-gray-100);
        border-radius: var(--radius-md);
      }
      .stat-card--danger {
        background: var(--color-danger-soft);
        border-color: var(--color-danger-border);
      }
      .stat-card__icon {
        font-size: 20px;
      }
      .stat-card__body {
        display: flex;
        flex-direction: column;
        gap: 2px;
      }
      .stat-card__value {
        font-family: var(--font-mono);
        font-size: var(--text-xl);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .stat-card--danger .stat-card__value {
        color: var(--color-danger);
      }
      .stat-card__label {
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }
      .stat-card--danger .stat-card__label {
        color: var(--color-danger);
      }
      .section {
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
      }
      .section__label {
        margin: 0;
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }
      .key-chips {
        display: flex;
        flex-wrap: wrap;
        gap: 4px;
      }
      .key-chip {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        padding: 2px 8px;
        border-radius: var(--radius-xs);
      }
      .key-more {
        font-size: var(--text-xs);
        color: var(--color-gray-500);
        align-self: center;
        padding: 0 4px;
      }
      .instance-list {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: 2px;
      }
      .instance-link {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: var(--space-3);
        padding: 4px 8px;
        border-radius: var(--radius-sm);
        text-decoration: none;
        transition: background 120ms ease;
      }
      .instance-link:hover {
        background: var(--color-gray-100);
      }
      .instance-link code {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        color: var(--color-primary-dark);
      }
      .instance-link span {
        color: var(--color-gray-400);
        font-size: var(--text-xs);
      }
      .more {
        padding: 4px 8px;
        font-size: var(--text-xs);
        color: var(--color-gray-500);
        font-style: italic;
      }
    `,
  ],
})
export class ImpactPanelComponent {
  readonly impact = input.required<ImpactSummary>();

  protected visibleInstances(): readonly string[] {
    return this.impact().instanceIds.slice(0, 8);
  }

  protected visibleBusinessKeys(): readonly string[] {
    return this.impact().businessKeys.slice(0, 10);
  }

  protected shortId(id: string): string {
    return id.length > 12 ? id.slice(0, 10) + '…' : id;
  }
}
