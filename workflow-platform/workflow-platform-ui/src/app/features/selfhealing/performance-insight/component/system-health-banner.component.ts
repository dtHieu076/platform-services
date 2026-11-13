import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import type { SystemHealth } from '../../models';

@Component({
  selector: 'app-system-health-banner',
  standalone: true,
  imports: [TranslatePipe, DateRelativePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (health(); as h) {
      <div class="health" [attr.data-status]="tone()">
        <span class="health__dot" aria-hidden="true"></span>
        <div class="health__body">
          <div class="health__title">
            @switch (h.status) {
              @case ('NEVER_RAN') {
                {{ 'selfhealing.performance.health.neverRan' | translate }}
              }
              @case ('ERROR') {
                {{ 'selfhealing.performance.health.error' | translate }}
              }
              @default {
                {{ 'selfhealing.performance.health.lastCheck' | translate }}:
                <strong>{{ h.lastRunAt | dateRelative }}</strong>
              }
            }
          </div>
          <div class="health__meta">
            @if (h.totalElementsTracked > 0) {
              {{ 'selfhealing.performance.health.tracking' | translate: { count: h.totalElementsTracked } }}
              · {{ 'selfhealing.performance.health.ready' | translate: { count: h.totalElementsReady } }}
              @if (h.totalElementsLearning > 0) {
                · {{ 'selfhealing.performance.health.learning' | translate: { count: h.totalElementsLearning } }}
              }
              @if (h.lastRunElementsFailed > 0) {
                <span class="health__failed">
                  · {{ 'selfhealing.performance.health.failed' | translate: { count: h.lastRunElementsFailed } }}
                </span>
              }
            } @else {
              {{ 'selfhealing.performance.health.noElements' | translate }}
            }
          </div>
        </div>
        @if (h.activeAnomalies > 0) {
          <span class="health__anomaly">
            {{ 'selfhealing.performance.health.anomalies' | translate: { count: h.activeAnomalies } }}
          </span>
        }
      </div>
    }
  `,
  styles: [
    `
      .health {
        display: flex;
        align-items: center;
        gap: var(--space-4);
        padding: var(--space-4) var(--space-6);
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: var(--radius-lg);
        font-size: var(--text-sm);
      }
      .health__dot {
        width: 8px;
        height: 8px;
        border-radius: 50%;
        background: var(--muted);
        flex-shrink: 0;
      }
      .health[data-status='HEALTHY'] .health__dot {
        background: var(--success);
      }
      .health[data-status='STALE'] .health__dot {
        background: var(--warning);
      }
      .health[data-status='ERROR'] .health__dot {
        background: var(--danger);
      }
      .health[data-status='NEVER_RAN'] .health__dot {
        background: var(--muted);
      }
      .health__body {
        flex: 1;
        min-width: 0;
        display: flex;
        flex-direction: column;
        gap: 2px;
      }
      .health__title {
        font-weight: 500;
        color: var(--ink);
      }
      .health__title strong {
        color: var(--ink-strong);
      }
      .health__meta {
        color: var(--muted);
        font-size: var(--text-xs);
      }
      .health__anomaly {
        padding: 2px 10px;
        border-radius: var(--radius-pill);
        background: var(--warning-soft);
        color: var(--warning);
        font-size: var(--text-xs);
        font-weight: 600;
        white-space: nowrap;
      }
    `,
  ],
})
export class SystemHealthBannerComponent {
  readonly health = input<SystemHealth | null>(null);

  protected readonly tone = computed(() => this.health()?.status ?? 'NEVER_RAN');
}
