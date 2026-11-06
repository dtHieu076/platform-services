import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import type { ClassificationSource } from '../models';

const KEY_MAP: Record<ClassificationSource, string> = {
  CATALOG: 'selfhealing.source.catalog',
  LLM: 'selfhealing.source.ai',
  RULE: 'selfhealing.source.rule',
  MANUAL: 'selfhealing.source.manual',
};

@Component({
  selector: 'app-source-label',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span class="source" [class]="'source--' + keyLower()">
      {{ key() | translate }}
    </span>
  `,
  styles: [
    `
      .source {
        display: inline-flex;
        align-items: center;
        padding: 2px 8px;
        border-radius: var(--radius-sm);
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.04em;
        line-height: 1.4;
        white-space: nowrap;
      }
      .source--catalog {
        background: var(--color-gray-100);
        color: var(--color-gray-700);
      }
      .source--llm {
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
      }
      .source--rule {
        background: var(--color-info-soft);
        color: var(--color-info);
      }
      .source--manual {
        background: var(--color-gray-50);
        color: var(--color-gray-600);
        border: 1px solid var(--color-gray-200);
      }
    `,
  ],
})
export class SourceLabelComponent {
  readonly source = input<ClassificationSource | null | undefined>(null);

  protected readonly key = computed(() => {
    const s = this.source();
    return s ? (KEY_MAP[s] ?? '') : '';
  });

  protected readonly keyLower = computed(() => {
    const s = this.source();
    return s ? s.toLowerCase() : 'unknown';
  });
}
