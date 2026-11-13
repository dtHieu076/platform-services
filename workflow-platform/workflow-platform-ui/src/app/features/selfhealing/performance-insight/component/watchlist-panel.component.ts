import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import type { WatchElement } from '../../models';

@Component({
  selector: 'app-watchlist-panel',
  standalone: true,
  imports: [RouterLink, TranslatePipe, DateRelativePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (elements().length === 0) {
      <div class="empty">
        <h3>{{ 'selfhealing.performance.watchlist.empty.title' | translate }}</h3>
        <p>{{ 'selfhealing.performance.watchlist.empty.message' | translate }}</p>
      </div>
    } @else {
      <div class="list">
        <header class="list__head">
          <span class="col col--status"></span>
          <span class="col col--element">
            {{ 'selfhealing.performance.watchlist.cols.element' | translate }}
          </span>
          <span class="col col--process">
            {{ 'selfhealing.performance.watchlist.cols.process' | translate }}
          </span>
          <span class="col col--detail">
            {{ 'selfhealing.performance.watchlist.cols.detail' | translate }}
          </span>
          <span class="col col--action"></span>
        </header>
        @for (row of elements(); track row.processDefinitionId + '|' + row.elementId + '|' + row.jobType) {
          <div class="row" [attr.data-status]="row.status">
            <span class="status-dot" [attr.data-status]="row.status"></span>
            <span class="col col--element">
              <code>{{ row.elementName || row.elementId }}</code>
              <small>{{ row.jobType }}</small>
            </span>
            <span class="col col--process">
              {{ row.processName || row.processKey }}
            </span>
            <span class="col col--detail">
              @switch (row.status) {
                @case ('ANOMALY') {
                  <span class="badge badge--anomaly">
                    {{ 'selfhealing.performance.watchlist.status.anomaly' | translate }}
                  </span>
                }
                @case ('LEARNING') {
                  <span class="badge badge--learning">
                    {{ 'selfhealing.performance.watchlist.status.learning' | translate: { hours: row.hoursToReady } }}
                  </span>
                }
                @case ('STALE') {
                  <span class="badge badge--stale" [attr.title]="staleTooltip(row)">
                    {{ 'selfhealing.performance.watchlist.status.stale' | translate }}
                  </span>
                }
                @default {
                  <span class="badge badge--ok">
                    {{ 'selfhealing.performance.watchlist.status.ok' | translate }}
                  </span>
                }
              }
              <small class="detail-time">
                {{ 'selfhealing.performance.watchlist.lastAt' | translate }}: {{ row.lastBucketAt | dateRelative }}
              </small>
            </span>
            <span class="col col--action">
              @if (row.currentInsightId) {
                <a class="link" [routerLink]="['/selfhealing/performance-insights', row.currentInsightId]">
                  {{ 'selfhealing.performance.viewDetail' | translate }}
                </a>
              }
            </span>
          </div>
        }
      </div>
    }
  `,
  styles: [
    `
      .list {
        display: flex;
        flex-direction: column;
        gap: 2px;
      }
      .list__head,
      .row {
        display: grid;
        grid-template-columns: 16px 2fr 1.5fr 2fr 80px;
        gap: var(--space-4);
        align-items: center;
        padding: var(--space-3) var(--space-5);
      }
      .list__head {
        border-bottom: 1px solid var(--line);
        padding-bottom: var(--space-2);
        font-size: var(--text-xs);
        font-weight: 600;
        color: var(--muted);
        text-transform: uppercase;
      }
      .row {
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: var(--radius-md);
      }
      .row[data-status='ANOMALY'] {
        border-color: var(--warning-border);
        background: var(--warning-soft);
      }
      .row[data-status='LEARNING'] {
        background: var(--surface-soft);
      }
      .row[data-status='STALE'] {
        opacity: 0.7;
      }
      .status-dot {
        width: 8px;
        height: 8px;
        border-radius: 50%;
        background: var(--success);
      }
      .status-dot[data-status='ANOMALY'] {
        background: var(--warning);
      }
      .status-dot[data-status='LEARNING'] {
        background: var(--info);
      }
      .status-dot[data-status='STALE'] {
        background: var(--muted);
      }
      .col code {
        font-family: var(--font-mono);
        font-size: var(--text-sm);
      }
      .col small {
        display: block;
        font-size: var(--text-xs);
        color: var(--muted);
        margin-top: 2px;
      }
      .col--detail {
        display: flex;
        flex-direction: column;
        gap: 2px;
      }
      .badge {
        display: inline-flex;
        padding: 2px 8px;
        border-radius: var(--radius-sm);
        font-size: var(--text-xs);
        font-weight: 600;
      }
      .badge--anomaly {
        background: var(--warning-soft);
        color: var(--warning);
      }
      .badge--learning {
        background: var(--info-soft, #eff6ff);
        color: var(--info, #1d4ed8);
      }
      .badge--stale {
        background: var(--surface-hover);
        color: var(--muted);
      }
      .badge--ok {
        background: var(--success-soft);
        color: var(--success);
      }
      .detail-time {
        font-size: var(--text-xs);
        color: var(--muted);
      }
      .link {
        color: var(--accent-ink);
        font-size: var(--text-sm);
        font-weight: 500;
      }
      .empty {
        padding: 60px var(--space-8);
        text-align: center;
        background: var(--surface);
        border: 1px dashed var(--line);
        border-radius: var(--radius-xl);
      }
      .empty h3 {
        margin: 0 0 var(--space-3);
        font-size: var(--text-lg);
        color: var(--ink);
      }
      .empty p {
        margin: 0;
        color: var(--muted);
      }
    `,
  ],
})
export class WatchlistPanelComponent {
  readonly elements = input.required<readonly WatchElement[]>();

  protected staleTooltip(row: WatchElement): string {
    if (!row.lastBucketAt) {
      return 'Không có job mới trong hơn 2 giờ. Có thể worker đã ngừng, hoặc element không còn được gọi. Xem Failure Inbox nếu nghi ngờ worker chết.';
    }
    const sinceMs = Date.now() - new Date(row.lastBucketAt).getTime();
    const hours = Math.max(1, Math.floor(sinceMs / 3_600_000));
    return `Không có job mới trong ${hours} giờ. Có thể worker đã ngừng, hoặc element không còn được gọi. Xem Failure Inbox nếu nghi ngờ worker chết.`;
  }
}
