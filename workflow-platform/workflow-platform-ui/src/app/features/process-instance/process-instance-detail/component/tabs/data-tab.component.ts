import { CommonModule } from '@angular/common';
import { Store } from '@ngrx/store';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { ProcessInstanceDetailState } from '../../types/process-instance-detail.state';
import { ChangeDetectionStrategy, Component, computed, effect, inject, input, signal } from '@angular/core';
import { VariableHistoryItem, VariableItem } from '../../../models';
import { ProcessInstanceHistoryActions } from '../../../process-instance-history/store/process-instance-history.action';
import { ProcessInstanceHistoryState } from '../../../process-instance-history/types/process-instance-history.state';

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
  private readonly store = inject(
    Store<{
      processInstanceDetail: ProcessInstanceDetailState;
      processInstanceHistory: ProcessInstanceHistoryState;
    }>,
  );

  readonly instanceId = input.required<string>();
  readonly variables = input<readonly VariableItem[]>([]);
  readonly elementHistory = input<readonly any[]>([]);

  private readonly state = this.store.selectSignal((s) => s.processInstanceDetail);
  private readonly latestVariables = computed(() => this.state()?.realtime?.latestVariables ?? new Map());
  private readonly historyState = this.store.selectSignal((s) => s.processInstanceHistory);

  protected readonly recentVariableChanges = computed(() => this.historyState()?.variables?.items ?? []);

  protected readonly variableHistoryStatus = computed(() => this.historyState()?.variables?.status ?? 'idle');

  protected readonly variableHistoryError = computed(() => this.historyState()?.variables?.error ?? null);

  constructor() {
    effect(() => {
      const id = this.instanceId();

      if (id) {
        this.store.dispatch(
          ProcessInstanceHistoryActions.loadVariableHistory({
            id,
            page: 1,
            pageSize: 5,
            sortBy: 'changedAt',
            sortDir: 'desc',
          }),
        );
      }
    });
  }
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
  protected changeSource(change: VariableHistoryItem): string {
    if (change.changeReason?.startsWith('[AI Agent]')) {
      return 'AI Agent';
    }

    return change.changedBy ? 'Người dùng' : 'Hệ thống';
  }

  protected changeReason(change: VariableHistoryItem): string | null {
    const reason = change.changeReason?.replace(/^\[AI Agent\]\s*/, '').trim();

    return reason || null;
  }

  protected isSensitiveVariable(name: string): boolean {
    return SENSITIVE_PATTERN.test(name);
  }

  protected formatHistoryValue(change: VariableHistoryItem, value: unknown): string {
    if (this.isSensitiveVariable(change.variableName) && !this.revealedSensitive().has(change.variableName)) {
      return '••••••••';
    }

    return this.formatValue(value);
  }
}
