import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';

import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { parseFailureError, shortClassName } from '../../../../core/utils/parse-failure-error';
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
            @if (exceptionClass(); as exc) {
              <code class="error-class">{{ exc }}</code>
            }
            @if (jobKey(); as jk) {
              <span class="error-job">
                Job
                <code>{{ jk }}</code>
              </span>
            }
            <span class="error-message">{{ errorMessage() }}</span>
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
        @if (item().agentSessionCount > 0) {
          <div class="meta">
            <dt>{{ 'selfhealing.failures.columns.agent' | translate }}</dt>
            <dd class="agent-badge" [attr.data-status]="agentTone()">
              <svg
                class="agent-badge__icon"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
                stroke-linecap="round"
                stroke-linejoin="round"
                aria-hidden="true">
                <rect x="3" y="11" width="18" height="10" rx="2"></rect>
                <circle cx="12" cy="5" r="2"></circle>
                <path d="M12 7v4"></path>
                <line x1="8" y1="16" x2="8" y2="16"></line>
                <line x1="16" y1="16" x2="16" y2="16"></line>
              </svg>
              <span>{{ item().agentSessionCount }} {{ 'selfhealing.failures.runs' | translate }}</span>
              @if (item().lastAgentSessionOutcome) {
                <span class="agent-badge__outcome">
                  · {{ outcomeLabelKey(item().lastAgentSessionOutcome!) | translate }}
                </span>
              } @else if (item().lastAgentSessionStatus) {
                <span class="agent-badge__status">· {{ item().lastAgentSessionStatus }}</span>
              }
            </dd>
          </div>
        }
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

      .error-class {
        display: inline-flex;
        padding: 2px 8px;
        background: #fef2f2;
        border: 1px solid #f0caca;
        border-radius: var(--radius-sm);
        color: var(--color-danger);
        font-family: var(--font-mono);
        font-size: var(--text-2xs);
        font-weight: var(--weight-semibold);
        white-space: nowrap;
      }

      .error-job {
        display: inline-flex;
        align-items: center;
        gap: 4px;
        padding: 2px 8px;
        background: var(--surface-soft);
        border: 1px solid var(--line);
        border-radius: var(--radius-sm);
        font-size: var(--text-2xs);
        color: var(--muted);
        white-space: nowrap;

        code {
          font-family: var(--font-mono);
          font-size: var(--text-2xs);
          color: var(--ink);
          font-weight: var(--weight-semibold);
        }
      }

      .error-message {
        color: var(--color-gray-700);
        font-weight: 500;
        display: -webkit-box;
        -webkit-line-clamp: 2;
        -webkit-box-orient: vertical;
        overflow: hidden;
        flex: 1 1 100%;
        min-width: 0;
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

      /* ── Agent badge (fix: trước đây bị nest nhầm trong .fingerprint) ── */
      .agent-badge {
        display: inline-flex;
        align-items: center;
        gap: 4px;
        padding: 2px 8px;
        border-radius: var(--radius-sm);
        font-size: var(--text-xs);
        font-weight: var(--weight-semibold);
        background: var(--color-gray-100);
        color: var(--color-gray-700);
        white-space: nowrap;
      }
      .agent-badge__icon {
        width: 12px;
        height: 12px;
        flex-shrink: 0;
        display: block;
      }
      .agent-badge[data-status='success'] {
        background: var(--color-success-soft);
        color: var(--color-success);
      }
      .agent-badge[data-status='warning'] {
        background: var(--color-warning-soft);
        color: var(--color-warning);
      }
      .agent-badge[data-status='danger'] {
        background: var(--color-danger-soft);
        color: var(--color-danger);
      }
      .agent-badge__outcome,
      .agent-badge__status {
        font-weight: var(--weight-normal);
      }
    `,
  ],
})
export class FailureGroupCardComponent {
  readonly item = input.required<FailureListItem>();

  protected readonly parsedError = computed(() => parseFailureError(this.item().normalizedMessage));

  protected readonly titleText = computed(() => {
    const i = this.item();
    if (i.processName && i.elementName) return `${i.processName} - ${i.elementName}`;
    if (i.processName) return i.processName;
    if (i.jobType) return i.jobType;
    return this.shortId(i.fingerprint);
  });

  /** Message chính, đã được parse + trim + cắt theo từ. */
  protected readonly errorMessage = computed(() => {
    const parsed = this.parsedError();
    if (parsed.message && parsed.message !== 'Không có mô tả lỗi') {
      return parsed.message;
    }
    return this.item().errorCode ?? 'Không có thông điệp lỗi chi tiết';
  });

  protected readonly exceptionClass = computed(() => {
    const parsed = this.parsedError();
    return shortClassName(parsed.exceptionClass) ?? shortClassName(parsed.rawClass);
  });

  protected readonly jobKey = computed(() => this.parsedError().jobKey);

  protected readonly isSlaAtRisk = computed(() => {
    const sla = this.item().slaDeadline;
    if (!sla) return false;
    return new Date(sla).getTime() - Date.now() < 60 * 60 * 1000;
  });

  /** Tone của agent badge dựa trên trạng thái session gần nhất. */
  protected readonly agentTone = computed<'success' | 'warning' | 'danger' | 'neutral'>(() => {
    const i = this.item();
    if (i.lastAgentSessionOutcome === 'RESOLVED_VERIFIED' || i.lastAgentSessionOutcome === 'NO_ACTION_NEEDED') {
      return 'success';
    }
    if (i.lastAgentSessionStatus === 'WAITING_APPROVAL' || i.lastAgentSessionStatus === 'WAITING_HUMAN') {
      return 'warning';
    }
    if (i.lastAgentSessionStatus === 'FAILED' || i.lastAgentSessionOutcome === 'HANDED_OFF') {
      return 'danger';
    }
    return 'neutral';
  });

  protected outcomeLabelKey(outcome: string): string {
    switch (outcome) {
      case 'RESOLVED_VERIFIED':
        return 'selfhealing.agent.outcome.resolvedVerified';
      case 'MITIGATED_UNVERIFIED':
        return 'selfhealing.agent.outcome.mitigated';
      case 'HANDED_OFF':
        return 'selfhealing.agent.outcome.handedOff';
      case 'NO_ACTION_NEEDED':
        return 'selfhealing.agent.outcome.noAction';
      default:
        return outcome;
    }
  }

  protected shortId(id: string | null | undefined): string {
    if (!id) return '';
    return id.length > 12 ? id.slice(0, 10) + '…' : id;
  }
}
