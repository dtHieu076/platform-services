import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { FailureStatusPillComponent } from '../../share/failure-status-pill.component';
import type { FailureTransition } from '../../models';

const ACTOR_LABEL: Record<string, string> = {
  USER: 'Người dùng',
  SYSTEM: 'Hệ thống',
  POLICY: 'Chính sách',
  LLM: 'AI',
};

@Component({
  selector: 'app-failure-timeline',
  standalone: true,
  imports: [TranslatePipe, DateRelativePipe, FailureStatusPillComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <h2 class="panel__title">{{ 'selfhealing.detail.timeline.title' | translate }}</h2>
      </header>
      <div class="panel__body">
        @if (transitions().length === 0) {
          <p class="empty-note">{{ 'selfhealing.detail.timeline.empty' | translate }}</p>
        } @else {
          <ol class="timeline">
            @for (t of transitions(); track t.id) {
              <li class="timeline__item">
                <div class="timeline__rail">
                  <span class="timeline__dot"></span>
                </div>
                <div class="timeline__body">
                  <div class="timeline__head">
                    @if (t.fromStatus) {
                      <app-failure-status-pill [status]="t.fromStatus" />
                      <span class="timeline__arrow">→</span>
                    }
                    <app-failure-status-pill [status]="t.toStatus" />
                  </div>
                  @if (t.reason) {
                    <p class="timeline__reason">{{ t.reason }}</p>
                  }
                  <div class="timeline__meta">
                    <span class="actor">
                      {{ actorLabel(t.actorType) }}
                      @if (t.actorName) {
                        · {{ t.actorName }}
                      }
                    </span>
                    <span class="timeline__time">{{ t.occurredAt | dateRelative }}</span>
                  </div>
                </div>
              </li>
            }
          </ol>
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
      .timeline {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
      }
      .timeline__item {
        display: grid;
        grid-template-columns: 20px 1fr;
        gap: var(--space-3);
        padding-bottom: var(--space-4);
        position: relative;
      }
      .timeline__item:not(:last-child)::before {
        content: '';
        position: absolute;
        left: 9px;
        top: 14px;
        bottom: 0;
        width: 2px;
        background: var(--color-gray-200);
      }
      .timeline__rail {
        padding-top: 4px;
        display: flex;
        justify-content: center;
      }
      .timeline__dot {
        width: 8px;
        height: 8px;
        border-radius: 50%;
        background: var(--color-primary);
        box-shadow: 0 0 0 3px var(--color-primary-soft);
        flex-shrink: 0;
      }
      .timeline__body {
        display: flex;
        flex-direction: column;
        gap: 4px;
        min-width: 0;
      }
      .timeline__head {
        display: flex;
        align-items: center;
        gap: 6px;
        flex-wrap: wrap;
      }
      .timeline__arrow {
        color: var(--color-gray-400);
        font-size: var(--text-xs);
      }
      .timeline__reason {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-700);
        line-height: var(--leading-normal);
      }
      .timeline__meta {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: 4px;
        font-size: var(--text-2xs);
        color: var(--color-gray-500);
      }
      .actor {
        font-weight: var(--weight-semibold);
      }
      .timeline__time {
        font-family: var(--font-mono);
      }
    `,
  ],
})
export class FailureTimelineComponent {
  readonly transitions = input<readonly FailureTransition[]>([]);

  protected actorLabel(actorType: string): string {
    return ACTOR_LABEL[actorType.toUpperCase()] ?? actorType;
  }
}
