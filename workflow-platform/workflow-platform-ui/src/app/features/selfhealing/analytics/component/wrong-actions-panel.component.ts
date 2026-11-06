import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';

import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { ActionTypeLabelPipe } from '../../share/action-type-label.pipe';
import type { WrongActionItem } from '../../models';

@Component({
  selector: 'app-wrong-actions-panel',
  standalone: true,
  imports: [RouterLink, TranslatePipe, DateRelativePipe, ActionTypeLabelPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <div>
          <h3 class="panel__title">{{ 'selfhealing.analytics.wrongActionsPanel.title' | translate }}</h3>
          <p class="panel__subtitle">{{ 'selfhealing.analytics.wrongActionsPanel.subtitle' | translate }}</p>
        </div>
        <span
          class="count-badge"
          [class.count-badge--zero]="items().length === 0"
          [class.count-badge--danger]="items().length > 0">
          {{ items().length }}
        </span>
      </header>

      @if (items().length === 0) {
        <div class="empty-success">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
            <path d="M5 13l4 4L19 7" />
          </svg>
          <span>{{ 'selfhealing.analytics.wrongActionsPanel.empty' | translate }}</span>
        </div>
      } @else {
        <div class="table-wrapper">
          <table class="data-table">
            <thead>
              <tr>
                <th>{{ 'selfhealing.analytics.wrongActionsPanel.cols.failure' | translate }}</th>
                <th>{{ 'selfhealing.analytics.wrongActionsPanel.cols.action' | translate }}</th>
                <th>{{ 'selfhealing.analytics.wrongActionsPanel.cols.approvedBy' | translate }}</th>
                <th>{{ 'selfhealing.analytics.wrongActionsPanel.cols.outcome' | translate }}</th>
                <th>{{ 'selfhealing.analytics.wrongActionsPanel.cols.occurredAt' | translate }}</th>
              </tr>
            </thead>
            <tbody>
              @for (w of items(); track w.failureId + w.occurredAt) {
                <tr>
                  <td>
                    <a [routerLink]="['/selfhealing', w.failureId]" class="failure-link">
                      <code>{{ shortId(w.failureId) }}</code>
                    </a>
                  </td>
                  <td>{{ w.actionType | actionTypeLabel | translate }}</td>
                  <td>{{ w.approvedBy }}</td>
                  <td>
                    <span class="outcome">{{ w.outcome }}</span>
                  </td>
                  <td class="mono">{{ w.occurredAt | dateRelative }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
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
        display: flex;
        justify-content: space-between;
        align-items: flex-start;
        gap: var(--space-4);
        padding: var(--space-5) var(--space-7);
        border-bottom: 1px solid var(--color-gray-100);
      }
      .panel__title {
        margin: 0 0 2px;
        font-size: var(--text-md);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .panel__subtitle {
        margin: 0;
        font-size: var(--text-xs);
        color: var(--color-gray-500);
      }
      .count-badge {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        min-width: 32px;
        height: 26px;
        padding: 0 10px;
        border-radius: var(--radius-pill);
        font-family: var(--font-mono);
        font-size: var(--text-sm);
        font-weight: var(--weight-bold);
      }
      .count-badge--zero {
        background: var(--color-success-soft);
        color: var(--color-success);
      }
      .count-badge--danger {
        background: var(--color-danger-soft);
        color: var(--color-danger);
      }
      .empty-success {
        display: flex;
        align-items: center;
        gap: var(--space-4);
        padding: var(--space-7);
        background: #f0fdf4;
        color: var(--color-success);
        font-size: var(--text-base);
        font-weight: var(--weight-semibold);
      }
      .empty-success svg {
        width: 22px;
        height: 22px;
        flex-shrink: 0;
      }
      .table-wrapper {
        overflow-x: auto;
      }
      .data-table {
        width: 100%;
        border-collapse: collapse;
        font-size: var(--text-sm);
      }
      .data-table th {
        padding: 10px 14px;
        text-align: left;
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
        background: var(--color-gray-50);
        border-bottom: 1px solid var(--color-gray-200);
      }
      .data-table td {
        padding: 10px 14px;
        border-bottom: 1px solid var(--color-gray-100);
        color: var(--color-gray-700);
      }
      .data-table tbody tr:hover {
        background: var(--bg-hover);
      }
      .data-table tbody tr:last-child td {
        border-bottom: none;
      }
      .failure-link code {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        color: var(--color-primary-dark);
        background: var(--color-primary-soft);
        padding: 2px 6px;
        border-radius: var(--radius-xs);
      }
      .failure-link:hover code {
        background: var(--color-primary-border);
      }
      .outcome {
        display: inline-flex;
        padding: 2px 8px;
        border-radius: var(--radius-sm);
        background: var(--color-danger-soft);
        color: var(--color-danger);
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
      }
      .mono {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        color: var(--color-gray-500);
      }
    `,
  ],
})
export class WrongActionsPanelComponent {
  readonly items = input<readonly WrongActionItem[]>([]);
  protected shortId(id: string): string {
    return id.length > 12 ? id.slice(0, 10) + '…' : id;
  }
}
