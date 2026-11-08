import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';

import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { AiBadgeComponent } from '../../share/ai-badge.component';
import { FailureStatusPillComponent } from '../../share/failure-status-pill.component';
import { FailureTypeIconComponent } from '../../share/failure-type-icon.component';
import { SeverityBadgeComponent } from '../../share/severity-badge.component';
import type { FailureListItem } from '../../models';

@Component({
  selector: 'app-failure-group-card',
  standalone: true,
  imports: [
    RouterLink,
    TranslatePipe,
    DateRelativePipe,
    AiBadgeComponent,
    FailureStatusPillComponent,
    FailureTypeIconComponent,
    SeverityBadgeComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <a class="card" [routerLink]="['/selfhealing', item().id]">
      <div class="card__header">
        <app-failure-type-icon [type]="item().type" />
        <div class="card__title-block">
          <div class="card__title-row">
            <h3 class="card__title">{{ titleText() }}</h3>
            @if (item().aiSuggested) {
              <app-ai-badge />
            }
          </div>

          <p class="card__subtitle">
            @if (item().normalizedMessage || item().errorCode) {
              <span class="error-message">
                {{ item().normalizedMessage || item().errorCode }}
              </span>
            } @else {
              <span class="error-message error-message--empty">Không có thông điệp lỗi chi tiết</span>
            }
          </p>
        </div>
      </div>

      <div class="card__badges">
        <app-severity-badge [severity]="item().severity" />
        <app-failure-status-pill [status]="item().status" />
      </div>

      <dl class="card__meta">
        <div class="meta">
          <dt>{{ 'selfhealing.failures.columns.instances' | translate }}</dt>
          <dd class="mono">{{ item().affectedInstanceCount }}</dd>
        </div>
        @if (item().slaDeadline) {
          <div class="meta">
            <dt>{{ 'selfhealing.failures.columns.sla' | translate }}</dt>
            <dd class="mono" [class.meta--danger]="isSlaAtRisk()">
              {{ item().slaDeadline | dateRelative }}
            </dd>
          </div>
        }
        <div class="meta">
          <dt>{{ 'selfhealing.failures.columns.detectedAt' | translate }}</dt>
          <dd class="mono">{{ item().detectedAt | dateRelative }}</dd>
        </div>
        <div class="meta">
          <dt>Fingerprint</dt>
          <dd class="mono fingerprint" [title]="item().fingerprint">
            {{ shortId(item().fingerprint) }}
          </dd>
        </div>
      </dl>
    </a>
  `,
  styles: [
    `
      :host {
        display: block;
      }

      .card {
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
        padding: var(--space-5) var(--space-6);
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: var(--radius-lg);
        text-decoration: none;
        color: inherit;
        transition: all var(--duration-normal) var(--easing-standard);
      }

      .card:hover {
        border-color: #a8b4c4;
        box-shadow: 0 4px 16px rgba(21, 36, 59, 0.06);
        transform: translateY(-1px);
      }

      .card__header {
        display: flex;
        align-items: flex-start;
        gap: var(--space-4);
        min-width: 0;
      }
      .card__title-block {
        flex: 1;
        min-width: 0;
      }
      .card__title-row {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        flex-wrap: wrap;
        margin-bottom: 6px;
      }

      .card__title {
        margin: 0;
        font-family: var(--font-sans);
        font-size: 15px;
        font-weight: 600;
        line-height: var(--leading-snug);
        color: var(--ink);
      }

      .card__subtitle {
        margin: 0;
        display: flex;
        flex-wrap: wrap;
        align-items: center;
        gap: 6px;
        font-family: var(--font-sans);
        font-size: var(--text-sm);
        line-height: 1.5;
      }

      .error-message {
        color: var(--color-gray-700);
        font-weight: 500;
        display: -webkit-box;
        -webkit-line-clamp: 2;
        -webkit-box-orient: vertical;
        overflow: hidden;
      }
      .error-message--empty {
        color: var(--color-gray-500);
        font-style: italic;
      }

      .card__badges {
        display: flex;
        flex-wrap: wrap;
        gap: var(--space-4);
        align-items: center;
      }

      .card__meta {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
        gap: var(--space-4);
        margin: 0;
        padding-top: var(--space-4);
        border-top: 1px solid var(--line-soft);
      }

      .meta {
        display: flex;
        flex-direction: column;
        gap: 4px;
        min-width: 0;
      }

      .meta dt {
        font-family: var(--font-sans);
        font-size: var(--text-xs);
        font-weight: 600;
        text-transform: uppercase;
        letter-spacing: 0.04em;
        color: var(--muted);
      }

      .meta dd {
        margin: 0;
        font-size: var(--text-sm);
        font-weight: 500;
        color: var(--ink);
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }

      .meta dd.mono {
        font-family: var(--font-sans);
        font-variant-numeric: tabular-nums;
      }

      .meta--danger {
        color: var(--danger) !important;
      }

      .fingerprint {
        display: inline-block;
        align-self: flex-start;
        padding: 2px 8px;
        background: var(--surface-soft);
        border: 1px solid var(--line);
        border-radius: var(--radius-sm);
        color: var(--muted) !important;
        font-family: var(--font-mono) !important;
        font-size: var(--text-xs) !important;
        cursor: help;
      }
    `,
  ],
})
export class FailureGroupCardComponent {
  readonly item = input.required<FailureListItem>();

  protected readonly titleText = computed(() => {
    const i = this.item();
    if (i.processName && i.elementName) return `${i.processName} - ${i.elementName}`;
    if (i.processName) return i.processName;
    if (i.jobType) return i.jobType;
    return this.shortId(i.fingerprint);
  });

  protected readonly isSlaAtRisk = computed(() => {
    const sla = this.item().slaDeadline;
    if (!sla) return false;
    return new Date(sla).getTime() - Date.now() < 60 * 60 * 1000;
  });

  protected shortId(id: string | null | undefined): string {
    if (!id) return '';
    return id.length > 12 ? id.slice(0, 10) + '…' : id;
  }
}
