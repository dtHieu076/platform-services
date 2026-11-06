import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import { DEFAULT_FEATURE_FLAGS, FEATURE_FLAGS } from '../../../../core/feature-flags/feature-flag.token';
import { AiBadgeComponent } from '../../share/ai-badge.component';
import { ConfidenceMeterComponent } from '../../share/confidence-meter.component';
import { SourceLabelComponent } from '../../share/source-label.component';
import type { Diagnosis, Finding } from '../../models';

@Component({
  selector: 'app-diagnosis-panel',
  standalone: true,
  imports: [TranslatePipe, AiBadgeComponent, ConfidenceMeterComponent, SourceLabelComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <h2 class="panel__title">{{ 'selfhealing.detail.diagnosis.title' | translate }}</h2>
        @if (diagnosis(); as d) {
          @if (d.source) {
            <app-source-label [source]="d.source" />
          }
        }
      </header>

      @if (!diagnosis()) {
        <div class="panel__body">
          <p class="empty-note">
            {{
              (aiEnabled() ? 'selfhealing.detail.diagnosis.noDiagnosis' : 'selfhealing.degraded.noAiDiagnosis')
                | translate
            }}
          </p>
        </div>
      } @else {
        <div class="panel__body">
          @if (diagnosis()!.source === 'LLM') {
            <div class="ai-row">
              <app-ai-badge />
              @if (diagnosis()!.llmModel) {
                <span class="llm-model">
                  Model:
                  <code>{{ diagnosis()!.llmModel }}</code>
                </span>
              }
            </div>
          }

          <p class="explanation">{{ diagnosis()!.businessExplanation }}</p>

          <div class="confidence-row">
            <span class="confidence-label">{{ 'selfhealing.detail.diagnosis.confidence' | translate }}</span>
            <app-confidence-meter [value]="diagnosis()!.confidence" />
          </div>

          @if (diagnosis()!.rootCauses.length > 0) {
            <div class="section">
              <h3 class="section__label">{{ 'selfhealing.detail.diagnosis.rootCauses' | translate }}</h3>
              <ul class="cause-list">
                @for (rc of diagnosis()!.rootCauses; track rc.summary) {
                  <li class="cause-item">
                    <div class="cause-item__head">
                      <span class="cause-item__summary">{{ rc.summary }}</span>
                      <app-confidence-meter [value]="rc.confidence" />
                    </div>
                    <p class="cause-item__detail">{{ rc.detail }}</p>
                    @if (rc.evidenceIds.length > 0) {
                      <div class="evidence-links">
                        @for (id of rc.evidenceIds; track id) {
                          <button type="button" class="evidence-chip" (click)="evidenceClick.emit(id)">
                            {{ shortEvidenceId(id) }}
                          </button>
                        }
                      </div>
                    }
                  </li>
                }
              </ul>
            </div>
          }

          @if (findings().length > 0) {
            <div class="section">
              <h3 class="section__label">{{ 'selfhealing.detail.diagnosis.evidence' | translate }}</h3>
              <div class="evidence-links">
                @for (f of findings(); track f.evidenceId) {
                  <button type="button" class="evidence-chip" (click)="evidenceClick.emit(f.evidenceId)">
                    {{ shortEvidenceId(f.evidenceId) }}
                  </button>
                }
              </div>
            </div>
          }
        </div>
      }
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
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: var(--space-4);
        padding: var(--space-5) var(--space-7);
        border-bottom: 1px solid var(--color-gray-100);
      }
      .panel__title {
        margin: 0;
        font-size: var(--text-lg);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .panel__body {
        padding: var(--space-6) var(--space-7);
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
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
      .ai-row {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        flex-wrap: wrap;
      }
      .llm-model {
        font-size: var(--text-xs);
        color: var(--color-gray-500);
      }
      .llm-model code {
        font-family: var(--font-mono);
        background: var(--color-gray-100);
        padding: 1px 6px;
        border-radius: var(--radius-xs);
      }
      .explanation {
        margin: 0;
        font-size: var(--text-base);
        line-height: var(--leading-relaxed);
        color: var(--color-gray-700);
      }
      .confidence-row {
        display: flex;
        align-items: center;
        gap: var(--space-4);
      }
      .confidence-label {
        font-size: var(--text-sm);
        color: var(--color-gray-500);
        min-width: 100px;
      }
      .section {
        display: flex;
        flex-direction: column;
        gap: var(--space-3);
      }
      .section__label {
        margin: 0;
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }
      .cause-list {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: var(--space-4);
      }
      .cause-item {
        padding: var(--space-4) var(--space-5);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        display: flex;
        flex-direction: column;
        gap: var(--space-3);
      }
      .cause-item__head {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: var(--space-4);
      }
      .cause-item__summary {
        font-weight: var(--weight-semibold);
        font-size: var(--text-base);
        color: var(--color-gray-900);
      }
      .cause-item__detail {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-600);
        line-height: var(--leading-normal);
      }
      .evidence-links {
        display: flex;
        flex-wrap: wrap;
        gap: 6px;
      }
      .evidence-chip {
        padding: 3px 10px;
        border-radius: var(--radius-sm);
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        border: 1px solid var(--color-primary-border);
        font-family: var(--font-mono);
        font-size: var(--text-2xs);
        font-weight: var(--weight-semibold);
        cursor: pointer;
        transition: all 120ms ease;
      }
      .evidence-chip:hover {
        background: var(--color-primary);
        color: #fff;
        border-color: var(--color-primary);
      }
    `,
  ],
})
export class DiagnosisPanelComponent {
  private readonly flags = inject(FEATURE_FLAGS, { optional: true }) ?? DEFAULT_FEATURE_FLAGS;

  readonly diagnosis = input<Diagnosis | null>(null);
  readonly findings = input<readonly Finding[]>([]);
  readonly evidenceClick = output<string>();

  protected readonly aiEnabled = () => this.flags.selfhealingAiEnabled;
  protected readonly shortEvidenceId = (id: string) => (id.length > 12 ? id.slice(0, 10) + '…' : id);
}
