import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { BpmnFinding } from '../../../models';
import { PdSeverityBadgeComponent } from '../pd-severity-badge/pd-severity-badge.component';

@Component({
  selector: 'pd-finding-card',
  standalone: true,
  imports: [TranslatePipe, PdSeverityBadgeComponent],
  template: `
    <article class="pd-finding-card" [attr.data-status]="finding().reviewStatus">
      <header class="pd-finding-card__header">
        <div class="pd-finding-card__badges">
          <pd-severity-badge [severity]="finding().severity" />
          <span class="pd-finding-card__priority">
            {{ 'processDefinition.review.priority' | translate }} {{ finding().priority }}
          </span>
        </div>

        @if (finding().reviewStatus === 'ACCEPTED') {
          <span class="pd-finding-card__status pd-finding-card__status--accepted">Đã áp dụng bản vá</span>
        } @else if (finding().reviewStatus === 'DISMISSED') {
          <span class="pd-finding-card__status pd-finding-card__status--dismissed">
            {{ 'processDefinition.review.status.dismissed' | translate }}
          </span>
        }
      </header>

      <h4 class="pd-finding-card__title">{{ finding().title }}</h4>

      @if (finding().elementName || finding().elementId) {
        <div class="pd-finding-card__element">
          <span class="pd-finding-card__label">{{ 'processDefinition.review.location' | translate }}:</span>
          <span class="pd-finding-card__element-name">
            {{ finding().elementName || finding().elementId }}
          </span>
        </div>
      }

      @if (finding().impact) {
        <div class="pd-finding-card__section">
          <span class="pd-finding-card__label">{{ 'processDefinition.review.impact' | translate }}</span>
          <p class="pd-finding-card__text">{{ finding().impact }}</p>
        </div>
      }

      <!-- HIỂN THỊ TRỰC TIẾP BẢN VÁ DẠNG CODE BLOCK -->
      @if (finding().suggestedPatch) {
        <div class="pd-finding-card__section">
          <span class="pd-finding-card__label">Đề xuất sửa đổi:</span>
          <pre class="pd-finding-card__code">{{ finding().suggestedPatch }}</pre>
        </div>
      }

      @if (finding().reviewStatus === 'OPEN') {
        <footer class="pd-finding-card__actions">
          <!-- Đổi tên nút thành Áp dụng bản vá -->
          <button type="button" class="btn btn--primary btn--sm" [disabled]="pending()" (click)="accept.emit()">
            <svg
              style="width: 14px; height: 14px; margin-right: 4px;"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2"
              stroke-linecap="round"
              stroke-linejoin="round">
              <path d="M12 20h9"></path>
              <path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z"></path>
            </svg>
            Áp dụng bản vá
          </button>
          <button type="button" class="btn btn--secondary btn--sm" [disabled]="pending()" (click)="dismiss.emit()">
            {{ 'processDefinition.review.action.dismiss' | translate }}
          </button>
        </footer>
      }
    </article>
  `,

  styles: [
    `
      :host {
        display: block;
      }

      .pd-finding-card {
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
        padding: var(--space-8);
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: var(--radius-xl);
        transition: border-color var(--duration-normal) var(--easing-standard);
      }
      .pd-finding-card:hover {
        border-color: #a8b4c4;
      }
      .pd-finding-card[data-status='DISMISSED'] {
        opacity: 0.55;
      }
      .pd-finding-card[data-status='ACCEPTED'] {
        border-color: var(--success-border);
      }

      .pd-finding-card__header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: var(--space-5);
        flex-wrap: wrap;
      }

      .pd-finding-card__badges {
        display: flex;
        align-items: center;
        gap: var(--space-5);
        flex-wrap: wrap;
      }

      .pd-finding-card__priority {
        font-size: var(--text-xs);
        color: var(--muted);
        font-weight: var(--weight-medium);
        font-variant-numeric: tabular-nums;
      }

      .pd-finding-card__status {
        font-size: var(--text-xs);
        font-weight: var(--weight-medium);
        color: var(--muted);
      }
      .pd-finding-card__status--accepted {
        color: var(--success);
      }
      .pd-finding-card__status--dismissed {
        color: var(--muted);
      }

      .pd-finding-card__title {
        margin: 0;
        font-size: var(--text-md);
        font-weight: var(--weight-medium);
        line-height: var(--leading-snug);
        color: var(--ink);
      }

      .pd-finding-card__element {
        display: flex;
        gap: var(--space-3);
        align-items: baseline;
        font-size: var(--text-sm);
        color: var(--muted);
      }

      .pd-finding-card__element-name {
        color: var(--ink);
        font-weight: var(--weight-medium);
      }

      .pd-finding-card__section {
        display: flex;
        flex-direction: column;
        gap: var(--space-3);
      }

      .pd-finding-card__label {
        font-size: var(--text-xs);
        font-weight: var(--weight-medium);
        color: var(--muted);
      }

      .pd-finding-card__text {
        margin: 0;
        font-size: var(--text-base);
        line-height: var(--leading-relaxed);
        color: var(--ink);
        white-space: pre-wrap;
      }

      .pd-finding-card__link {
        align-self: flex-start;
        font-size: var(--text-sm);
      }

      .pd-finding-card__actions {
        display: flex;
        flex-wrap: wrap;
        gap: var(--space-4);
        padding-top: var(--space-6);
        border-top: 1px solid var(--line-soft);
        margin-top: var(--space-2);
      }

      .pd-finding-card__code {
        margin: 8px 0 0;
        padding: 12px;
        background: #1e1e1e; /* Dark theme cho code nổi bật */
        color: #d4d4d4;
        font-family: monospace;
        font-size: 12px;
        border-radius: 6px;
        overflow-x: auto;
        white-space: pre-wrap;
        word-break: break-all;
      }
    `,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdFindingCardComponent {
  readonly finding = input.required<BpmnFinding>();
  readonly pending = input<boolean>(false);

  readonly accept = output<void>();
  readonly dismiss = output<void>();
  readonly viewDetail = output<void>();
  readonly viewOnDiagram = output<void>();
}
