import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { PdModalShellComponent } from '../../../share/ui/pd-modal-shell/pd-modal-shell.component';
import { PdSeverityBadgeComponent } from '../../../share/ui/pd-severity-badge/pd-severity-badge.component';
import { BpmnFinding } from '../../../models';

@Component({
  selector: 'pd-finding-detail-modal',
  standalone: true,
  imports: [TranslatePipe, PdModalShellComponent, PdSeverityBadgeComponent],
  template: `
    <pd-modal-shell title="processDefinition.review.detailModal.title" size="lg" (close)="close.emit()">
      <div class="pd-finding-detail">
        <header class="pd-finding-detail__header">
          <div class="pd-finding-detail__badges">
            <pd-severity-badge [severity]="finding().severity" />
            <span class="pd-finding-detail__priority">
              {{ 'processDefinition.review.priority' | translate }} {{ finding().priority }}
            </span>
          </div>
          <h3 class="pd-finding-detail__title">{{ finding().title }}</h3>
        </header>

        @if (finding().elementName || finding().elementId) {
          <div class="pd-finding-detail__section">
            <h4>{{ 'processDefinition.review.location' | translate }}</h4>
            <code class="code-inline">{{ finding().elementName || finding().elementId }}</code>
          </div>
        }

        @if (finding().impact) {
          <div class="pd-finding-detail__section">
            <h4>{{ 'processDefinition.review.impact' | translate }}</h4>
            <p>{{ finding().impact }}</p>
          </div>
        }

        @if (finding().suggestedPatch) {
          <div class="pd-finding-detail__section">
            <h4>{{ 'processDefinition.review.suggestion' | translate }}</h4>
            <pre class="code-block">{{ finding().suggestedPatch }}</pre>
          </div>
        }

        @if (finding().reviewStatus !== 'OPEN') {
          <div class="pd-finding-detail__section">
            <h4>{{ 'processDefinition.review.statusLabel' | translate }}</h4>
            <p>
              @if (finding().reviewStatus === 'ACCEPTED') {
                {{ 'processDefinition.review.status.accepted' | translate }}
              } @else {
                {{ 'processDefinition.review.status.dismissed' | translate }}
              }
              @if (finding().reviewNote) {
                — {{ finding().reviewNote }}
              }
            </p>
          </div>
        }
      </div>

      <div class="modal-actions">
        @if (finding().reviewStatus === 'OPEN') {
          <button type="button" class="btn btn--primary" [disabled]="pending()" (click)="accept.emit()">
            {{ 'processDefinition.review.action.accept' | translate }}
          </button>
          <button type="button" class="btn btn--secondary" [disabled]="pending()" (click)="dismiss.emit()">
            {{ 'processDefinition.review.action.dismiss' | translate }}
          </button>
        }
        <button type="button" class="btn btn--secondary" (click)="close.emit()">
          {{ 'common.actions.close' | translate }}
        </button>
      </div>
    </pd-modal-shell>
  `,

  styles: [
    `
      .pd-finding-detail {
        display: flex;
        flex-direction: column;
        gap: var(--space-7);
      }

      .pd-finding-detail__header {
        display: flex;
        flex-direction: column;
        gap: var(--space-4);
      }

      .pd-finding-detail__badges {
        display: flex;
        align-items: center;
        gap: var(--space-5);
      }

      .pd-finding-detail__priority {
        font-size: var(--text-xs);
        color: var(--muted);
        font-weight: var(--weight-medium);
        font-variant-numeric: tabular-nums;
      }

      .pd-finding-detail__title {
        margin: 0;
        font-size: var(--text-md);
        font-weight: var(--weight-medium);
        line-height: var(--leading-snug);
        color: var(--ink);
      }

      .pd-finding-detail__section {
        display: flex;
        flex-direction: column;
        gap: var(--space-4);
      }

      .pd-finding-detail__section h4 {
        margin: 0;
        font-size: var(--text-sm);
        font-weight: var(--weight-medium);
        color: var(--ink);
      }

      .pd-finding-detail__section p {
        margin: 0;
        font-size: var(--text-base);
        line-height: var(--leading-relaxed);
        color: var(--muted);
        white-space: pre-wrap;
      }
    `,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdFindingDetailModalComponent {
  readonly finding = input.required<BpmnFinding>();
  readonly pending = input<boolean>(false);

  readonly close = output<void>();
  readonly accept = output<void>();
  readonly dismiss = output<void>();
}
