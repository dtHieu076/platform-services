import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Store } from '@ngrx/store';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { VariableItem } from '../../../models';
import { ProcessInstanceDetailState } from '../../types/process-instance-detail.state';

export type VariableCategory = 'business' | 'technical' | 'sensitive';

export interface VariableView {
  readonly name: string;
  readonly value: unknown;
  readonly formattedValue: string;
  readonly category: VariableCategory;
  readonly setBy: string | null;
  readonly setAt: string | null;
  readonly scopeElementInstanceKey: number | null;
  readonly masked: boolean;
}

const SENSITIVE_PATTERN = /(password|token|secret|ssn|credit|auth|api[_-]?key)/i;

@Component({
  selector: 'app-data-tab',
  standalone: true,
  imports: [CommonModule, DateRelativePipe],
  templateUrl: './data-tab.component.html',
  styleUrl: './data-tab.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DataTabComponent {
  private readonly store = inject(Store<{ processInstanceDetail: ProcessInstanceDetailState }>);

  readonly variables = input<readonly VariableItem[]>([]);
  readonly elementHistory = input<readonly any[]>([]);

  private readonly state = this.store.selectSignal((s) => s.processInstanceDetail);
  private readonly latestVariables = computed(() => this.state()?.realtime?.latestVariables ?? new Map());

  protected readonly showTechnical = signal(false);
  protected readonly revealedSensitive = signal<Set<string>>(new Set());

  protected readonly businessVariables = computed(() => this.buildViews().filter((v) => v.category === 'business'));

  protected readonly technicalVariables = computed(() => this.buildViews().filter((v) => v.category === 'technical'));

  protected readonly sensitiveVariables = computed(() => this.buildViews().filter((v) => v.category === 'sensitive'));

  private buildViews(): VariableView[] {
    const list = this.variables();
    const history = this.elementHistory();
    const patches = this.latestVariables();
    const revealed = this.revealedSensitive();

    // Map source element -> name để tra "set bởi"
    const elementNameByKey = new Map<number, string>();
    for (const h of history) {
      if (h.elementInstanceKey != null) {
        elementNameByKey.set(h.elementInstanceKey, h.elementName || h.elementId);
      }
    }

    return list.map((v) => {
      const name = v.variableName ?? '';
      const patch = patches.get(name);
      const value = patch ? patch.newValue : v.currentValue;
      const category = this.categorize(name, value);
      const masked = category === 'sensitive' && !revealed.has(name);

      const scopeKey = v.scopeElementInstanceKey ?? null;
      const setBy = scopeKey != null ? (elementNameByKey.get(scopeKey) ?? null) : 'Instance scope';

      return {
        name,
        value,
        formattedValue: this.formatValue(value),
        category,
        setBy,
        setAt: patch?.occurredAt ?? v.updatedAt ?? null,
        scopeElementInstanceKey: scopeKey,
        masked,
      };
    });
  }

  private categorize(name: string, value: unknown): VariableCategory {
    if (!name) return 'business';
    if (name.startsWith('_')) return 'technical';
    if (name === 'businessKey') return 'technical';
    if (SENSITIVE_PATTERN.test(name)) return 'sensitive';
    return 'business';
  }

  protected formatValue(value: unknown): string {
    if (value == null) return '—';
    if (Array.isArray(value)) {
      const preview = value
        .slice(0, 2)
        .map((x) => JSON.stringify(x))
        .join(', ');
      return `[${value.length} mục: ${preview}${value.length > 2 ? '…' : ''}]`;
    }
    if (typeof value === 'object') {
      const s = JSON.stringify(value);
      return s.length > 120 ? s.slice(0, 120) + '…' : s;
    }
    const s = String(value);
    return s.length > 120 ? s.slice(0, 120) + '…' : s;
  }

  protected onToggleTechnical(): void {
    this.showTechnical.update((v) => !v);
  }

  protected onReveal(name: string): void {
    this.revealedSensitive.update((set) => {
      const next = new Set(set);
      next.add(name);
      return next;
    });
  }

  protected onHide(name: string): void {
    this.revealedSensitive.update((set) => {
      const next = new Set(set);
      next.delete(name);
      return next;
    });
  }
}
