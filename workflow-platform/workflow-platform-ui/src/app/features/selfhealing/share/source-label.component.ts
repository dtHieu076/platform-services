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
        padding: 2px 7px;
        border-radius: var(--radius-sm);
        background: transparent;
        border: 1px solid var(--line);
        color: var(--muted);
        font-family: var(--font-sans);
        font-size: var(--text-2xs);
        font-weight: var(--weight-medium);
        text-transform: uppercase;
        letter-spacing: 0.04em;
        line-height: 1.4;
        white-space: nowrap;
      }
      .source--catalog {
        color: var(--muted);
      }
      .source--llm {
        color: var(--accent-ink);
        border-color: var(--accent-ink);
      }
      .source--rule {
        color: var(--info);
        border-color: rgba(30, 64, 175, 0.4);
      }
      .source--manual {
        color: var(--muted);
        border-color: var(--line);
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