import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, input, output, signal } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { parseFailureError, shortClassName } from '../../../../core/utils/parse-failure-error';
import { FailureStatusPillComponent } from '../../share/failure-status-pill.component';
import { FailureTypeIconComponent } from '../../share/failure-type-icon.component';
import { SeverityBadgeComponent } from '../../share/severity-badge.component';
import type { FailureDetail } from '../../models';
import type { ParsedFailureError } from '../../../../core/utils/parse-failure-error';

@Component({
  selector: 'app-failure-header',
  standalone: true,
  imports: [
    TranslatePipe,
    DateRelativePipe,
    SeverityBadgeComponent,
    FailureStatusPillComponent,
    FailureTypeIconComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="hero">
      <div class="hero__breadcrumb">
        <app-failure-type-icon [type]="detail().type" />
        @if (processDisplayName()) {
          <span class="crumb crumb--process">{{ processDisplayName() }}</span>
          @if (elementDisplayName()) {
            <span class="crumb-sep">›</span>
            <span class="crumb crumb--element">{{ elementDisplayName() }}</span>
          }
        } @else if (elementDisplayName()) {
          <span class="crumb crumb--element">{{ elementDisplayName() }}</span>
        }
      </div>

      <div class="hero__title-row">
        <h1 class="hero__title">{{ errorTitle() }}</h1>
        <div class="hero__badges">
          <app-severity-badge [severity]="detail().severity" />
          <app-failure-status-pill [status]="detail().status" />
        </div>
      </div>

      @if (errorSubtitle(); as sub) {
        <p class="hero__subtitle">{{ sub }}</p>
      }

      <div class="hero__meta">
        @if (exceptionClass(); as exc) {
          <span class="meta-chip meta-chip--exception">
            <span class="meta-chip__icon">
              <svg
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
                stroke-linecap="round"
                stroke-linejoin="round"
                aria-hidden="true">
                <path
                  d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"></path>
                <line x1="12" y1="9" x2="12" y2="13"></line>
                <line x1="12" y1="17" x2="12.01" y2="17"></line>
              </svg>
            </span>
            <span class="meta-chip__label">Exception:</span>
            <span class="meta-chip__value">{{ exc }}</span>
          </span>
        }

        @if (jobKey(); as jk) {
          <span class="meta-chip meta-chip--job">
            <span class="meta-chip__icon">
              <svg
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
                stroke-linecap="round"
                stroke-linejoin="round"
                aria-hidden="true">
                <rect x="2" y="7" width="20" height="14" rx="2" ry="2"></rect>
                <path d="M16 21V5a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v16"></path>
              </svg>
            </span>
            <span class="meta-chip__label">Job:</span>
            <span class="meta-chip__value">{{ jk }}</span>
          </span>
        }

        <span class="meta-chip">
          <span class="meta-chip__icon">
            <svg
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2"
              stroke-linecap="round"
              stroke-linejoin="round"
              aria-hidden="true">
              <rect x="3" y="4" width="18" height="18" rx="2" ry="2"></rect>
              <line x1="16" y1="2" x2="16" y2="6"></line>
              <line x1="8" y1="2" x2="8" y2="6"></line>
              <line x1="3" y1="10" x2="21" y2="10"></line>
            </svg>
          </span>
          <span class="meta-chip__label">{{ 'selfhealing.detail.header.detectedAt' | translate }}:</span>
          <span class="meta-chip__value">{{ detail().detectedAt | dateRelative }}</span>
        </span>

        <span class="meta-chip">
          <span class="meta-chip__icon">
            <svg
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2"
              stroke-linecap="round"
              stroke-linejoin="round"
              aria-hidden="true">
              <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"></path>
              <circle cx="9" cy="7" r="4"></circle>
              <path d="M23 21v-2a4 4 0 0 0-3-3.87"></path>
              <path d="M16 3.13a4 4 0 0 1 0 7.75"></path>
            </svg>
          </span>
          <span class="meta-chip__label">{{ 'selfhealing.detail.header.affectedInstances' | translate }}:</span>
          <span class="meta-chip__value">{{ detail().impact.affectedInstanceCount }}</span>
        </span>

        @if (countdown(); as c) {
          <span class="meta-chip" [class.meta-chip--danger]="c.atRisk">
            <span class="meta-chip__icon">
              <svg
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
                stroke-linecap="round"
                stroke-linejoin="round"
                aria-hidden="true">
                <circle cx="12" cy="12" r="10"></circle>
                <polyline points="12 6 12 12 16 14"></polyline>
              </svg>
            </span>
            <span class="meta-chip__label">SLA:</span>
            <span class="meta-chip__value">{{ c.label }}</span>
          </span>
        }

        @if (detail().aiSuggested) {
          <span class="meta-chip meta-chip--ai">
            <span class="meta-chip__icon">
              <svg
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
                stroke-linecap="round"
                stroke-linejoin="round"
                aria-hidden="true">
                <path d="M12 3l1.9 5.7L19.6 10l-5.7 1.9L12 17.6l-1.9-5.7L4.4 10l5.7-1.3L12 3z"></path>
              </svg>
            </span>
            <span class="meta-chip__value">{{ 'selfhealing.detail.header.diagnosedByAi' | translate }}</span>
          </span>
        }
      </div>

      <div class="hero__actions">
        <button type="button" class="btn btn--secondary" (click)="refresh.emit()">
          {{ 'common.actions.refresh' | translate }}
        </button>
        @if (detail().status === 'ESCALATED' || detail().status === 'AWAITING_APPROVAL') {
          <button type="button" class="btn btn--danger" (click)="escalate.emit()">
            {{ 'selfhealing.approval.escalate' | translate }}
          </button>
        }
        @if (detail().status === 'VERIFYING' || detail().status === 'REMEDIATING') {
          <button type="button" class="btn btn--primary" (click)="verify.emit()">
            {{ 'selfhealing.approval.verifyNow' | translate }}
          </button>
        }
      </div>

      <div class="hero__tech-ref" [attr.title]="'Fingerprint: ' + detail().fingerprint">
        <span class="tech-ref__label">ID:</span>
        <code>{{ shortFingerprint() }}</code>
      </div>
    </header>
  `,
  styles: [
    `
      .hero {
        display: flex;
        flex-direction: column;
        gap: var(--space-4);
        padding: var(--space-7) var(--space-8);
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-xl);
        box-shadow: var(--shadow-sm);
      }
      .hero__breadcrumb {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        flex-wrap: wrap;
        font-size: var(--text-sm);
        color: var(--color-gray-600);
      }
      .crumb--process {
        font-weight: var(--weight-semibold);
        color: var(--color-primary-dark);
        background: var(--color-primary-soft);
        padding: 2px 10px;
        border-radius: var(--radius-sm);
      }
      .crumb--element {
        color: var(--color-gray-700);
        font-weight: var(--weight-medium);
      }
      .crumb-sep {
        color: var(--color-gray-300);
        font-weight: var(--weight-bold);
      }
      .hero__title-row {
        display: flex;
        align-items: flex-start;
        gap: var(--space-4);
        flex-wrap: wrap;
      }
      .hero__title {
        flex: 1;
        min-width: 0;
        margin: 0;
        font-size: var(--text-xl);
        font-weight: var(--weight-bold);
        line-height: var(--leading-snug);
        color: var(--color-gray-900);
        overflow-wrap: anywhere;
      }
      .hero__badges {
        display: flex;
        flex-wrap: wrap;
        gap: var(--space-2);
        align-items: center;
      }
      .hero__subtitle {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-600);
        line-height: var(--leading-relaxed);
      }
      .hero__meta {
        display: flex;
        flex-wrap: wrap;
        gap: var(--space-3);
        padding-top: var(--space-3);
        border-top: 1px dashed var(--color-gray-200);
      }
      .meta-chip {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        padding: 6px 12px;
        background: var(--color-gray-50);
        border: 1px solid var(--color-gray-100);
        border-radius: var(--radius-sm);
        font-size: var(--text-xs);
      }
      .meta-chip__icon {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        color: var(--color-gray-500);
        flex-shrink: 0;
      }
      .meta-chip__icon svg {
        width: 14px;
        height: 14px;
        display: block;
      }
      .meta-chip__label {
        color: var(--color-gray-500);
        font-weight: var(--weight-semibold);
      }
      .meta-chip__value {
        color: var(--color-gray-900);
        font-family: var(--font-mono);
        font-weight: var(--weight-semibold);
      }
      .meta-chip--danger {
        background: var(--color-danger-soft);
        border-color: var(--color-danger-border);
      }
      .meta-chip--danger .meta-chip__icon,
      .meta-chip--danger .meta-chip__label,
      .meta-chip--danger .meta-chip__value {
        color: var(--color-danger);
      }
      .meta-chip--ai {
        background: var(--color-primary-soft);
        border-color: var(--color-primary-border);
      }
      .meta-chip--ai .meta-chip__icon,
      .meta-chip--ai .meta-chip__value {
        color: var(--color-primary-dark);
      }
      .meta-chip--exception {
        background: #fef2f2;
        border-color: #f0caca;
      }
      .meta-chip--exception .meta-chip__icon,
      .meta-chip--exception .meta-chip__label,
      .meta-chip--exception .meta-chip__value {
        color: var(--color-danger);
      }
      .meta-chip--job {
        background: var(--color-gray-50);
      }
      .hero__actions {
        display: flex;
        flex-wrap: wrap;
        gap: var(--space-3);
        padding-top: var(--space-3);
      }
      .hero__tech-ref {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        font-size: var(--text-2xs);
        color: var(--color-gray-400);
        cursor: help;
        align-self: flex-start;
      }
      .hero__tech-ref code {
        font-family: var(--font-mono);
        background: var(--color-gray-100);
        padding: 1px 6px;
        border-radius: var(--radius-xs);
      }
      .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        height: 36px;
        padding: 0 var(--space-6);
        border: 1px solid transparent;
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-base);
        font-weight: var(--weight-semibold);
        white-space: nowrap;
        cursor: pointer;
        transition: all 150ms var(--easing-standard);
      }
      .btn--primary {
        background: var(--color-primary);
        color: #fff;
      }
      .btn--primary:hover {
        background: var(--color-primary-dark);
      }
      .btn--secondary {
        background: #fff;
        color: var(--color-gray-700);
        border-color: var(--color-gray-300);
      }
      .btn--secondary:hover {
        background: var(--color-gray-50);
      }
      .btn--danger {
        background: #fff;
        color: var(--color-danger);
        border-color: var(--color-danger-border);
      }
      .btn--danger:hover {
        background: var(--color-danger-soft);
      }
    `,
  ],
})
export class FailureHeaderComponent {
  readonly detail = input.required<FailureDetail>();
  readonly refresh = output<void>();
  readonly escalate = output<void>();
  readonly verify = output<void>();

  protected readonly parsedError = computed<ParsedFailureError>(() =>
    parseFailureError(this.detail().normalizedMessage),
  );

  protected readonly processDisplayName = computed(() => {
    const d = this.detail();
    if (d.processName) return d.processName;
    return d.jobType ? `Quy trình: ${d.jobType}` : 'Quy trình không xác định';
  });

  protected readonly elementDisplayName = computed(() => {
    const d = this.detail();
    if (d.elementName) return d.elementName;
    return d.elementId ? `Bước: ${d.elementId}` : 'Bước không xác định';
  });

  protected readonly errorTitle = computed(() => {
    const d = this.detail();
    const parsed = this.parsedError();

    // Ưu tiên parsed message (đã trim + cắt theo từ)
    if (parsed.message && parsed.message !== 'Không có mô tả lỗi') {
      return parsed.message;
    }

    // Fallback theo errorCode
    if (d.errorCode) return d.errorCode;

    // Fallback theo type
    switch (d.type) {
      case 'JOB_FAILED':
        return 'Tác vụ thất bại';
      case 'INCIDENT':
        return 'Sự cố cần can thiệp';
      case 'STUCK':
        return 'Quy trình bị treo';
      case 'WORKER_SILENT':
        return 'Worker không phản hồi';
      default:
        return 'Sự cố không xác định';
    }
  });

  protected readonly errorSubtitle = computed(() => {
    const d = this.detail();
    // Chỉ hiển thị errorCode như subtitle khi nó không bị trùng với title
    if (
      d.errorCode &&
      d.normalizedMessage &&
      d.normalizedMessage !== d.errorCode &&
      d.errorCode !== this.errorTitle()
    ) {
      return `Mã lỗi: ${d.errorCode}`;
    }
    return null;
  });

  protected readonly exceptionClass = computed(() => {
    const parsed = this.parsedError();
    return shortClassName(parsed.exceptionClass) ?? shortClassName(parsed.rawClass);
  });

  protected readonly jobKey = computed(() => this.parsedError().jobKey);

  protected readonly shortFingerprint = computed(() => {
    const fp = this.detail().fingerprint;
    return fp.length > 16 ? fp.slice(0, 12) + '…' : fp;
  });

  private readonly now = signal(Date.now());

  constructor() {
    const id = setInterval(() => this.now.set(Date.now()), 30_000);
    inject(DestroyRef).onDestroy(() => clearInterval(id));
  }

  protected readonly countdown = computed(() => {
    const deadline = this.detail().slaDeadline;
    if (!deadline) return null;
    const diffMs = new Date(deadline).getTime() - this.now();
    const atRisk = diffMs < 60 * 60 * 1000;
    if (diffMs <= 0) return { label: 'ĐÃ QUÁ HẠN', atRisk: true };
    const minutes = Math.floor(diffMs / 60_000);
    const hours = Math.floor(minutes / 60);
    const days = Math.floor(hours / 24);
    let label: string;
    if (days > 0) label = `${days}d ${hours % 24}h`;
    else if (hours > 0) label = `${hours}h ${minutes % 60}m`;
    else label = `${minutes}m`;
    return { label, atRisk };
  });
}
