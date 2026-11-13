import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import type { CatalogPlaybook, PlaybookStep, PlaybookVerification } from '../../models';

@Component({
  selector: 'app-playbook-preview',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="playbook">
      <header class="playbook__summary">
        <div class="playbook__metric">
          <span class="playbook__metric-value">{{ playbook().steps.length }}</span>
          <span class="playbook__metric-label">{{ 'selfhealing.catalog.suggestions.stepsUnit' | translate }}</span>
        </div>
        <div class="playbook__metric">
          <span class="playbook__metric-value">{{ playbook().verification.length }}</span>
          <span class="playbook__metric-label">
            {{ 'selfhealing.catalog.suggestions.verificationsUnit' | translate }}
          </span>
        </div>
        @if (hasAutoStep()) {
          <div class="playbook__metric playbook__metric--accent">
            <span class="playbook__metric-value">AUTO</span>
            <span class="playbook__metric-label">
              {{ 'selfhealing.catalog.suggestions.autoAvailable' | translate }}
            </span>
          </div>
        }
      </header>

      @if (playbook().steps.length > 0) {
        <section class="playbook__section">
          <h4 class="playbook__section-title">
            {{ 'selfhealing.catalog.suggestions.stepsTitle' | translate }}
          </h4>
          <ol class="playbook__steps">
            @for (step of playbook().steps; track step.order) {
              <li class="playbook__step">
                <div class="playbook__step-badge">{{ step.order }}</div>
                <div class="playbook__step-body">
                  <div class="playbook__step-head">
                    <svg
                      class="playbook__step-icon"
                      viewBox="0 0 24 24"
                      fill="none"
                      stroke="currentColor"
                      stroke-width="2"
                      stroke-linecap="round"
                      stroke-linejoin="round"
                      aria-hidden="true">
                      <path [attr.d]="stepIconPath(step.actionType)" />
                    </svg>
                    <span class="playbook__step-label">{{ actionLabel(step.actionType) }}</span>
                    @if (step.approvalOutcome === 'AUTO') {
                      <span class="playbook__step-tag playbook__step-tag--auto">
                        <span class="playbook__step-tag-dot"></span>
                        {{ 'selfhealing.catalog.suggestions.tagAuto' | translate }}
                      </span>
                    } @else if (step.policyDecision === 'NEED_APPROVAL') {
                      <span class="playbook__step-tag playbook__step-tag--approval">
                        <span class="playbook__step-tag-dot"></span>
                        {{ 'selfhealing.catalog.suggestions.tagApproval' | translate }}
                      </span>
                    }
                  </div>
                  @if (visibleParams(step); as params) {
                    <dl class="playbook__params">
                      @for (p of params; track p.key) {
                        <div class="playbook__param">
                          <dt class="playbook__param-key">{{ p.key }}</dt>
                          <dd class="playbook__param-value">{{ p.value }}</dd>
                        </div>
                      }
                    </dl>
                  }
                </div>
              </li>
            }
          </ol>
        </section>
      }

      @if (playbook().verification.length > 0) {
        <section class="playbook__section">
          <h4 class="playbook__section-title">
            {{ 'selfhealing.catalog.suggestions.verificationTitle' | translate }}
          </h4>
          <ul class="playbook__checks">
            @for (v of playbook().verification; track $index) {
              <li class="playbook__check" [attr.data-outcome]="v.outcome.toLowerCase()">
                <svg
                  class="playbook__check-icon"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                  aria-hidden="true">
                  <path [attr.d]="verificationIconPath(v.outcome)" />
                </svg>
                <span class="playbook__check-label">{{ verificationLabel(v) }}</span>
                <span class="playbook__check-outcome">
                  {{ 'selfhealing.catalog.suggestions.outcome.' + v.outcome.toLowerCase() | translate }}
                </span>
              </li>
            }
          </ul>
        </section>
      }
    </div>
  `,
  styles: [
    `
      :host {
        display: block;
      }

      .playbook {
        display: flex;
        flex-direction: column;
        gap: var(--space-6);
        padding: var(--space-5);
        background: var(--surface-soft);
        border: 1px solid var(--line-soft);
        border-radius: var(--radius-lg);
        animation: fade-in 150ms var(--easing-standard);
      }

      /* ── Summary row ─────────────────────────────── */
      .playbook__summary {
        display: flex;
        flex-wrap: wrap;
        gap: var(--space-6);
        padding-bottom: var(--space-5);
        border-bottom: 1px solid var(--line-soft);
      }
      .playbook__metric {
        display: flex;
        flex-direction: column;
        gap: 2px;
        min-width: 80px;
      }
      .playbook__metric-value {
        font-family: var(--font-sans);
        font-size: var(--text-xl);
        font-weight: var(--weight-medium);
        font-variant-numeric: tabular-nums;
        color: var(--ink);
        line-height: 1.2;
      }
      .playbook__metric-label {
        font-size: var(--text-xs);
        font-weight: var(--weight-medium);
        color: var(--muted);
      }
      .playbook__metric--accent .playbook__metric-value {
        color: var(--accent-ink);
      }

      /* ── Sections ────────────────────────────────── */
      .playbook__section {
        display: flex;
        flex-direction: column;
        gap: var(--space-4);
      }
      .playbook__section-title {
        margin: 0;
        font-size: var(--text-sm);
        font-weight: var(--weight-medium);
        color: var(--ink);
      }

      /* ── Steps timeline ──────────────────────────── */
      .playbook__steps {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: var(--space-4);
      }
      .playbook__step {
        display: flex;
        gap: var(--space-4);
        align-items: flex-start;
      }
      .playbook__step-badge {
        display: grid;
        place-items: center;
        width: 22px;
        height: 22px;
        flex-shrink: 0;
        border-radius: var(--radius-sm);
        background: var(--ink-strong);
        color: #ffffff;
        font-size: var(--text-xs);
        font-weight: var(--weight-medium);
        font-variant-numeric: tabular-nums;
        line-height: 1;
      }
      .playbook__step-body {
        flex: 1;
        min-width: 0;
        display: flex;
        flex-direction: column;
        gap: var(--space-3);
      }
      .playbook__step-head {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        flex-wrap: wrap;
      }
      .playbook__step-icon {
        width: 14px;
        height: 14px;
        flex-shrink: 0;
        color: var(--ink-strong);
      }
      .playbook__step-label {
        font-size: var(--text-base);
        font-weight: var(--weight-medium);
        color: var(--ink);
        line-height: var(--leading-relaxed);
      }
      .playbook__step-tag {
        display: inline-flex;
        align-items: center;
        gap: 4px;
        padding: 1px 8px;
        border: 1px solid var(--line);
        border-radius: var(--radius-sm);
        background: var(--surface);
        font-size: var(--text-2xs);
        font-weight: var(--weight-medium);
        color: var(--muted);
        text-transform: none;
        white-space: nowrap;
      }
      .playbook__step-tag-dot {
        width: 4px;
        height: 4px;
        border-radius: 50%;
        background: currentColor;
      }
      .playbook__step-tag--auto {
        color: var(--success);
        border-color: var(--success-border);
      }
      .playbook__step-tag--approval {
        color: var(--accent-ink);
        border-color: var(--color-primary-border);
      }

      /* ── Params table ────────────────────────────── */
      .playbook__params {
        margin: 0;
        padding: var(--space-3) var(--space-4);
        background: var(--surface);
        border: 1px solid var(--line-soft);
        border-radius: var(--radius-md);
        display: flex;
        flex-direction: column;
        gap: 2px;
      }
      .playbook__param {
        display: flex;
        justify-content: space-between;
        gap: var(--space-4);
        font-size: var(--text-xs);
        line-height: var(--leading-relaxed);
      }
      .playbook__param-key {
        font-family: var(--font-sans);
        font-weight: var(--weight-medium);
        color: var(--muted);
        white-space: nowrap;
      }
      .playbook__param-value {
        margin: 0;
        font-family: var(--font-sans);
        color: var(--ink);
        font-variant-numeric: tabular-nums;
        text-align: right;
        word-break: break-word;
        overflow-wrap: anywhere;
      }

      /* ── Verification checklist ──────────────────── */
      .playbook__checks {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
      }
      .playbook__check {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        padding: var(--space-3) var(--space-4);
        background: var(--surface);
        border: 1px solid var(--line-soft);
        border-radius: var(--radius-md);
        font-size: var(--text-sm);
        line-height: var(--leading-relaxed);
      }
      .playbook__check-icon {
        width: 14px;
        height: 14px;
        flex-shrink: 0;
        color: var(--muted);
      }
      .playbook__check[data-outcome='pass'] .playbook__check-icon {
        color: var(--success);
      }
      .playbook__check[data-outcome='fail'] .playbook__check-icon {
        color: var(--danger);
      }
      .playbook__check-label {
        flex: 1;
        min-width: 0;
        color: var(--ink);
      }
      .playbook__check-outcome {
        font-size: var(--text-2xs);
        font-weight: var(--weight-medium);
        text-transform: uppercase;
        letter-spacing: 0.04em;
        color: var(--muted);
      }
      .playbook__check[data-outcome='pass'] .playbook__check-outcome {
        color: var(--success);
      }
      .playbook__check[data-outcome='fail'] .playbook__check-outcome {
        color: var(--danger);
      }

      @keyframes fade-in {
        from {
          opacity: 0;
        }
        to {
          opacity: 1;
        }
      }
    `,
  ],
})
export class PlaybookPreviewComponent {
  readonly playbook = input.required<CatalogPlaybook>();

  protected readonly hasAutoStep = computed(() => this.playbook().steps.some((s) => s.approvalOutcome === 'AUTO'));

  protected visibleParams(step: PlaybookStep): readonly { key: string; value: string }[] {
    const entries: { key: string; value: string }[] = [];
    for (const [key, raw] of Object.entries(step.params)) {
      // Skip null/empty — không hữu ích cho user
      if (raw == null || raw === '') continue;
      entries.push({ key, value: this.formatParamValue(key, raw) });
    }
    // Sắp xếp: instanceId trước, rồi các key khác alphabet
    entries.sort((a, b) => {
      if (a.key === 'instanceId') return -1;
      if (b.key === 'instanceId') return 1;
      return a.key.localeCompare(b.key);
    });
    return entries.slice(0, 5);
  }

  private formatParamValue(key: string, value: unknown): string {
    if (typeof value === 'string') {
      return value.length > 60 ? value.slice(0, 57) + '…' : value;
    }
    if (typeof value === 'number' || typeof value === 'boolean') {
      return String(value);
    }
    if (Array.isArray(value)) {
      return `[${value.length} items]`;
    }
    if (typeof value === 'object' && value !== null) {
      const keys = Object.keys(value);
      return keys.length <= 3 ? '{' + keys.map((k) => `${k}`).join(', ') + '}' : `{${keys.length} fields}`;
    }
    return String(value);
  }

  protected actionLabel(actionType: string): string {
    switch (actionType) {
      case 'retry_incident':
      case 'RETRY':
        return 'Thử lại sự cố';
      case 'update_variable':
      case 'RESOLVE_WITH_VARIABLE':
        return 'Cập nhật biến';
      case 'terminate_instance':
      case 'CANCEL_INSTANCE':
        return 'Kết thúc instance';
      case 'move_token':
      case 'MODIFY_TOKEN':
        return 'Di chuyển token';
      case 'call_webhook':
      case 'CUSTOM_WEBHOOK':
        return 'Gọi webhook';
      case 'ESCALATE':
        return 'Chuyển người xử lý';
      default:
        return actionType;
    }
  }

  protected stepIconPath(actionType: string): string {
    switch (actionType) {
      case 'retry_incident':
      case 'RETRY':
        return 'M23 4v6h-6M1 20v-6h6M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15';
      case 'update_variable':
      case 'RESOLVE_WITH_VARIABLE':
        return 'M12 20h9M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z';
      case 'terminate_instance':
      case 'CANCEL_INSTANCE':
        return 'M18 6L6 18M6 6l12 12';
      case 'move_token':
      case 'MODIFY_TOKEN':
        return 'M5 12h14M12 5l7 7-7 7';
      case 'call_webhook':
      case 'CUSTOM_WEBHOOK':
        return 'M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2zM22 6l-10 7L2 6';
      default:
        return 'M9 12l2 2 4-4M21 12c0 4.97-4.03 9-9 9s-9-4.03-9-9 4.03-9 9-9 9 4.03 9 9z';
    }
  }

  protected verificationLabel(v: PlaybookVerification): string {
    switch (v.type) {
      case 'INCIDENT_CLOSED':
        return 'Incident đã đóng';
      case 'ELEMENT_PROGRESSED':
        return 'Element đã tiến triển';
      case 'JOB_COMPLETED':
        return 'Job đã hoàn thành';
      case 'INSTANCE_FINISHED':
        return 'Instance đã kết thúc';
      case 'NO_RECURRENCE':
        return 'Không tái phát';
      case 'WORKER_HEALTHY':
        return 'Worker hoạt động bình thường';
      default:
        return v.type;
    }
  }

  protected verificationIconPath(outcome: string): string {
    if (outcome === 'PASS') return 'M20 6L9 17l-5-5';
    if (outcome === 'FAIL') return 'M18 6L6 18M6 6l12 12';
    return 'M12 16v-4M12 8h.01M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0z';
  }
}
