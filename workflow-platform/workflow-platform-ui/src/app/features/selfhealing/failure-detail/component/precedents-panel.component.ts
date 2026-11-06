import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';

import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import type { Precedent } from '../../models';

const OUTCOME_EMOJI: Record<Precedent['outcome'], string> = {
  RESOLVED: '✅',
  ESCALATED: '⚠️',
  FAILED: '❌',
};

@Component({
  selector: 'app-precedents-panel',
  standalone: true,
  imports: [RouterLink, TranslatePipe, DateRelativePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <h2 class="panel__title">{{ 'selfhealing.detail.precedents.title' | translate }}</h2>
      </header>
      <div class="panel__body">
        @if (precedents().length === 0) {
          <p class="empty-note">{{ 'selfhealing.detail.precedents.empty' | translate }}</p>
        } @else {
          <ul class="list">
            @for (p of precedents(); track p.failureId) {
              <li>
                <a class="item" [routerLink]="['/selfhealing', p.failureId]">
                  <div class="item__head">
                    <span class="item__outcome" [class]="'item__outcome--' + p.outcome.toLowerCase()">
                      {{ outcomeEmoji(p.outcome) }}
                      {{ 'selfhealing.outcome.' + p.outcome.toLowerCase() | translate }}
                    </span>
                    <span class="item__time">{{ p.resolvedAt | dateRelative }}</span>
                  </div>
                  @if (p.processName) {
                    <p class="item__process">{{ p.processName }}</p>
                  }
                  @if (p.rootCause) {
                    <p class="item__cause">
                      <span class="item__label">Nguyên nhân:</span>
                      {{ p.rootCause }}
                    </p>
                  }
                  @if (p.action) {
                    <p class="item__action">
                      <span class="item__label">Đã fix:</span>
                      {{ p.action }}
                    </p>
                  }
                </a>
              </li>
            }
          </ul>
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
      }
      .empty-note {
        margin: 0;
        padding: var(--space-5);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        color: var(--color-gray-500);
        font-size: var(--text-sm);
        text-align: center;
      }
      .list {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
      }
      .item {
        display: flex;
        flex-direction: column;
        gap: 6px;
        padding: var(--space-3) var(--space-4);
        border-radius: var(--radius-md);
        text-decoration: none;
        color: inherit;
        border: 1px solid var(--color-gray-100);
        transition: background 120ms ease;
      }
      .item:hover {
        background: var(--color-gray-50);
        border-color: var(--color-primary-border);
      }
      .item__head {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: var(--space-2);
      }
      .item__outcome {
        display: inline-flex;
        align-items: center;
        gap: 4px;
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        padding: 2px 8px;
        border-radius: var(--radius-xs);
        text-transform: uppercase;
      }
      .item__outcome--resolved {
        background: var(--color-success-soft);
        color: var(--color-success);
      }
      .item__outcome--escalated {
        background: var(--color-warning-soft);
        color: var(--color-warning);
      }
      .item__outcome--failed {
        background: var(--color-danger-soft);
        color: var(--color-danger);
      }
      .item__time {
        font-size: var(--text-2xs);
        color: var(--color-gray-400);
        font-family: var(--font-mono);
      }
      .item__process {
        margin: 0;
        font-size: var(--text-sm);
        font-weight: var(--weight-semibold);
        color: var(--color-gray-800);
      }
      .item__cause,
      .item__action {
        margin: 0;
        font-size: var(--text-xs);
        color: var(--color-gray-600);
        line-height: 1.4;
      }
      .item__label {
        font-weight: var(--weight-semibold);
        color: var(--color-gray-700);
      }
    `,
  ],
})
export class PrecedentsPanelComponent {
  readonly precedents = input<readonly Precedent[]>([]);

  protected outcomeEmoji(outcome: Precedent['outcome']): string {
    return OUTCOME_EMOJI[outcome];
  }
}
