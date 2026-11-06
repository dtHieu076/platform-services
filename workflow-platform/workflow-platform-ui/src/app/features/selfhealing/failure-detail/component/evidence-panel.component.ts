import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import { ConfidenceMeterComponent } from '../../share/confidence-meter.component';
import type { EvidenceGroup, Finding } from '../../models';

const GROUP_ORDER: readonly EvidenceGroup[] = [
  'DATA_TYPE_MISMATCH',
  'DIFF_FROM_LAST_SUCCESS',
  'CHANGE_CORRELATION',
  'BLAST_RADIUS',
  'RETRY_PATTERN',
  'SILENT_SIGNAL',
  'PAST_INCIDENTS',
];

const GROUP_KEY: Record<EvidenceGroup, string> = {
  DATA_TYPE_MISMATCH: 'selfhealing.evidenceGroup.dataTypeMismatch',
  DIFF_FROM_LAST_SUCCESS: 'selfhealing.evidenceGroup.diffFromLastSuccess',
  CHANGE_CORRELATION: 'selfhealing.evidenceGroup.changeCorrelation',
  BLAST_RADIUS: 'selfhealing.evidenceGroup.blastRadius',
  RETRY_PATTERN: 'selfhealing.evidenceGroup.retryPattern',
  SILENT_SIGNAL: 'selfhealing.evidenceGroup.silentSignal',
  PAST_INCIDENTS: 'selfhealing.evidenceGroup.pastIncidents',
};

const GROUP_EMOJI: Record<EvidenceGroup, string> = {
  DATA_TYPE_MISMATCH: '🔢',
  DIFF_FROM_LAST_SUCCESS: '📊',
  CHANGE_CORRELATION: '📉',
  BLAST_RADIUS: '💥',
  RETRY_PATTERN: '🔄',
  SILENT_SIGNAL: '🤫',
  PAST_INCIDENTS: '📚',
};

interface GroupedFindings {
  readonly group: EvidenceGroup;
  readonly items: readonly Finding[];
}

@Component({
  selector: 'app-evidence-panel',
  standalone: true,
  imports: [TranslatePipe, ConfidenceMeterComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <h2 class="panel__title">{{ 'selfhealing.detail.evidence.title' | translate }}</h2>
        <span class="count-badge">{{ findings().length }}</span>
      </header>

      @if (grouped().length === 0) {
        <div class="panel__body">
          <p class="empty-note">{{ 'selfhealing.detail.evidence.empty' | translate }}</p>
        </div>
      } @else {
        <div class="panel__body">
          @for (g of grouped(); track g.group) {
            <div class="group">
              <button
                type="button"
                class="group__header"
                (click)="toggleGroup(g.group)"
                [attr.aria-expanded]="isExpanded(g.group)">
                <span class="group__emoji">{{ groupEmoji(g.group) }}</span>
                <span class="group__label">{{ groupKey(g.group) | translate }}</span>
                <span class="group__count">{{ g.items.length }}</span>
                <span class="group__chevron">{{ isExpanded(g.group) ? '▼' : '▶' }}</span>
              </button>

              @if (isExpanded(g.group)) {
                <ul class="finding-list">
                  @for (f of g.items; track f.evidenceId) {
                    <li class="finding">
                      <div class="finding__head">
                        @if (f.source === 'LLM') {
                          <span class="ai-chip">AI</span>
                        }
                        <app-confidence-meter [value]="f.confidence" />
                      </div>
                      <p class="finding__content">{{ f.content }}</p>
                      @if (f.dataRef) {
                        <button type="button" class="finding__action" (click)="onEvidenceClick($event, f.evidenceId)">
                          👁 {{ 'selfhealing.detail.evidence.viewer' | translate }}
                        </button>
                      }
                    </li>
                  }
                </ul>
              }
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
        padding: var(--space-5) var(--space-7);
        border-bottom: 1px solid var(--color-gray-100);
      }
      .panel__title {
        margin: 0;
        font-size: var(--text-lg);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .count-badge {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        min-width: 24px;
        height: 20px;
        padding: 0 8px;
        border-radius: var(--radius-pill);
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        font-family: var(--font-mono);
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
      }
      .panel__body {
        padding: var(--space-5) var(--space-7);
        display: flex;
        flex-direction: column;
        gap: var(--space-3);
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
      .group {
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
      }
      .group__header {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        padding: var(--space-3) var(--space-4);
        background: var(--color-gray-50);
        border: 1px solid var(--color-gray-100);
        border-radius: var(--radius-md);
        cursor: pointer;
        font: inherit;
        text-align: left;
        width: 100%;
        transition: background 120ms;
      }
      .group__header:hover {
        background: var(--color-gray-100);
      }
      .group__emoji {
        font-size: 16px;
      }
      .group__label {
        flex: 1;
        font-size: var(--text-sm);
        font-weight: var(--weight-semibold);
        color: var(--color-gray-800);
      }
      .group__count {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        color: var(--color-gray-500);
        background: #fff;
        padding: 1px 8px;
        border-radius: var(--radius-pill);
        border: 1px solid var(--color-gray-200);
      }
      .group__chevron {
        color: var(--color-gray-400);
        font-size: var(--text-xs);
      }
      .finding-list {
        list-style: none;
        margin: 0;
        padding: 0 0 0 var(--space-3);
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
      }
      .finding {
        padding: var(--space-3) var(--space-4);
        background: #fff;
        border: 1px solid var(--color-gray-100);
        border-radius: var(--radius-md);
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
      }
      .finding__head {
        display: flex;
        align-items: center;
        gap: var(--space-2);
      }
      .ai-chip {
        display: inline-flex;
        align-items: center;
        padding: 1px 6px;
        border-radius: var(--radius-xs);
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        font-size: 10px;
        font-weight: var(--weight-bold);
      }
      .finding__content {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-700);
        line-height: var(--leading-normal);
        white-space: pre-wrap;
      }
      .finding__action {
        align-self: flex-start;
        background: none;
        border: 0;
        padding: 0;
        color: var(--color-primary);
        font-size: var(--text-xs);
        font-weight: var(--weight-semibold);
        cursor: pointer;
      }
      .finding__action:hover {
        text-decoration: underline;
      }
    `,
  ],
})
export class EvidencePanelComponent {
  readonly findings = input<readonly Finding[]>([]);
  readonly evidenceClick = output<string>();

  private readonly expanded = signal<Set<EvidenceGroup>>(new Set(GROUP_ORDER));

  protected readonly grouped = computed<readonly GroupedFindings[]>(() => {
    const map = new Map<EvidenceGroup, Finding[]>();
    for (const f of this.findings()) {
      const arr = map.get(f.group) ?? [];
      arr.push(f);
      map.set(f.group, arr);
    }
    return GROUP_ORDER.filter((g) => map.has(g)).map((g) => ({
      group: g,
      items: map.get(g)!,
    }));
  });

  protected groupKey(g: EvidenceGroup): string {
    return GROUP_KEY[g];
  }

  protected groupEmoji(g: EvidenceGroup): string {
    return GROUP_EMOJI[g];
  }

  protected isExpanded(g: EvidenceGroup): boolean {
    return this.expanded().has(g);
  }

  protected toggleGroup(g: EvidenceGroup): void {
    this.expanded.update((set) => {
      const next = new Set(set);
      if (next.has(g)) next.delete(g);
      else next.add(g);
      return next;
    });
  }

  protected onEvidenceClick(event: MouseEvent, id: string): void {
    event.stopPropagation();
    this.evidenceClick.emit(id);
  }
}
