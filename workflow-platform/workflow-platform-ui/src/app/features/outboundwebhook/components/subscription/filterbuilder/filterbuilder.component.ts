import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  OutboundWebhookEventType,
  OutboundWebhookFieldType,
  OutboundWebhookFilter,
  OutboundWebhookFilterCondition,
  OutboundWebhookFilterGroup,
  OutboundWebhookFilterOperator,
} from '../../../models/outboundwebhook.model';
import {
  OUTBOUND_WEBHOOK_FILTER_OPERATOR_LABELS,
  OUTBOUND_WEBHOOK_OPERATORS_WITHOUT_VALUE,
} from '../../../outboundwebhook.constants';
@Component({
  selector: 'app-outboundwebhook-filterbuilder',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './filterbuilder.component.html',
  styleUrl: './filterbuilder.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FilterBuilderComponent {
  readonly value = input.required<OutboundWebhookFilter>();
  readonly eventTypes = input<OutboundWebhookEventType[]>([]);
  readonly disabled = input(false);
  readonly valueChange = output<OutboundWebhookFilter>();
  readonly operatorLabels = OUTBOUND_WEBHOOK_FILTER_OPERATOR_LABELS;
  readonly operators = Object.keys(OUTBOUND_WEBHOOK_FILTER_OPERATOR_LABELS) as OutboundWebhookFilterOperator[];
  // Kết quả kiểm tra điều kiện với sample payload
  readonly testResult = signal<{ matched: boolean; totalTested: number; matchedCount: number } | null>(null);
  fields = computed(() => {
    const list: { path: string; name: string; type: OutboundWebhookFieldType }[] = [];
    for (const e of this.eventTypes()) {
      for (const f of e.filterableFields) {
        if (!list.some((item) => item.path === f.path)) {
          list.push({ path: f.path, name: f.name, type: f.type });
        }
      }
    }
    return list;
  });
  // --- 1. TÁCH TRƯỜNG DÙNG CHUNG VÀ TRƯỜNG RIÊNG THEO SỰ KIỆN ĐÃ CHỌN ---
  readonly commonFields = computed(() => {
    const events = this.eventTypes();
    if (!events.length) return [];
    if (events.length === 1) return events[0].filterableFields;
    // Trường dùng chung là trường có mặt ở TẤT CẢ các sự kiện đã chọn
    return events[0].filterableFields.filter((f) =>
      events.every((e) => e.filterableFields.some((ef) => ef.path === f.path)),
    );
  });
  readonly specificFieldGroups = computed(() => {
    const events = this.eventTypes();
    if (events.length <= 1) return [];
    const commonPaths = new Set(this.commonFields().map((f) => f.path));
    return events
      .map((e) => ({
        eventCode: e.code,
        eventName: e.name,
        fields: e.filterableFields.filter((f) => !commonPaths.has(f.path)),
      }))
      .filter((g) => g.fields.length > 0);
  });
  // --- 2. CẢNH BÁO XUNG ĐỘT KHI LỌC TRƯỜNG RIÊNG VỚI LOGIC "AND" ---
  readonly conflictingConditions = computed(() => {
    const events = this.eventTypes();
    if (events.length <= 1) return [];
    if (this.value().logic !== 'AND') return [];
    const conflicts: { fieldName: string; fieldPath: string; presentIn: string[]; missingIn: string[] }[] = [];
    // Quét toàn bộ điều kiện ở root và trong nested groups
    const allConditions = [
      ...(this.value().conditions || []),
      ...(this.value().groups || []).flatMap((g) => g.conditions || []),
    ];
    for (const cond of allConditions) {
      if (!cond.field) continue;
      const presentIn = events.filter((e) => e.filterableFields.some((f) => f.path === cond.field));
      const missingIn = events.filter((e) => !e.filterableFields.some((f) => f.path === cond.field));
      if (missingIn.length > 0 && !conflicts.some((c) => c.fieldPath === cond.field)) {
        const fieldObj = presentIn[0]?.filterableFields.find((f) => f.path === cond.field);
        conflicts.push({
          fieldName: fieldObj?.name || cond.field,
          fieldPath: cond.field,
          presentIn: presentIn.map((e) => e.name),
          missingIn: missingIn.map((e) => e.name),
        });
      }
    }
    return conflicts;
  });
  getFieldType(path: string): OutboundWebhookFieldType {
    const field = this.fields().find((f) => f.path === path);
    return field ? field.type : 'STRING';
  }
  // --- Thao tác cấp Root ---
  addCondition(): void {
    const conditions = [
      ...(this.value().conditions || []),
      { field: '', operator: 'EQ' as OutboundWebhookFilterOperator, value: '' },
    ];
    this.valueChange.emit({ ...this.value(), conditions });
  }
  removeCondition(index: number): void {
    const conditions = (this.value().conditions || []).filter((_, i) => i !== index);
    this.valueChange.emit({ ...this.value(), conditions });
  }
  patchCondition(index: number, patch: Partial<OutboundWebhookFilterCondition>): void {
    const conditions = (this.value().conditions || []).map((item, i) => (i === index ? { ...item, ...patch } : item));
    this.valueChange.emit({ ...this.value(), conditions });
  }
  setLogic(logic: 'AND' | 'OR'): void {
    this.valueChange.emit({ ...this.value(), logic });
  }
  // --- Thao tác Nhóm lồng nhau (Nested Groups) ---
  addGroup(): void {
    const newGroup: OutboundWebhookFilterGroup = {
      logic: 'OR',
      conditions: [{ field: '', operator: 'EQ', value: '' }],
    };
    const groups = [...(this.value().groups || []), newGroup];
    this.valueChange.emit({ ...this.value(), groups });
  }
  removeGroup(groupIndex: number): void {
    const groups = (this.value().groups || []).filter((_, i) => i !== groupIndex);
    this.valueChange.emit({ ...this.value(), groups });
  }
  setGroupLogic(groupIndex: number, logic: 'AND' | 'OR'): void {
    const groups = (this.value().groups || []).map((g, i) => (i === groupIndex ? { ...g, logic } : g));
    this.valueChange.emit({ ...this.value(), groups });
  }
  addConditionToGroup(groupIndex: number): void {
    const groups = (this.value().groups || []).map((g, i) =>
      i === groupIndex
        ? {
            ...g,
            conditions: [...g.conditions, { field: '', operator: 'EQ' as OutboundWebhookFilterOperator, value: '' }],
          }
        : g,
    );
    this.valueChange.emit({ ...this.value(), groups });
  }
  removeConditionFromGroup(groupIndex: number, condIndex: number): void {
    const groups = (this.value().groups || []).map((g, i) =>
      i === groupIndex ? { ...g, conditions: g.conditions.filter((_, cIdx) => cIdx !== condIndex) } : g,
    );
    this.valueChange.emit({ ...this.value(), groups });
  }
  patchGroupCondition(groupIndex: number, condIndex: number, patch: Partial<OutboundWebhookFilterCondition>): void {
    const groups = (this.value().groups || []).map((g, i) =>
      i === groupIndex
        ? { ...g, conditions: g.conditions.map((c, cIdx) => (cIdx === condIndex ? { ...c, ...patch } : c)) }
        : g,
    );
    this.valueChange.emit({ ...this.value(), groups });
  }
  needsValue(operator: OutboundWebhookFilterOperator): boolean {
    return !OUTBOUND_WEBHOOK_OPERATORS_WITHOUT_VALUE.has(operator);
  }
  // --- KIỂM TRA ĐIỀU KIỆN TRỰC TIẾP VỚI SAMPLE PAYLOAD ---
  testFilter(): void {
    const events = this.eventTypes();
    if (!events.length) return;
    let matchedCount = 0;
    for (const event of events) {
      if (this.evaluateFilter(this.value(), event.samplePayload || {})) {
        matchedCount++;
      }
    }
    this.testResult.set({
      matched: matchedCount > 0,
      totalTested: events.length,
      matchedCount,
    });
  }
  private evaluateFilter(filter: OutboundWebhookFilter, payload: Record<string, unknown>): boolean {
    const conds = filter.conditions || [];
    const grps = filter.groups || [];
    if (!conds.length && !grps.length) return true;
    const condMatches =
      !conds.length ||
      (filter.logic === 'AND'
        ? conds.every((c) => this.evalCond(c, payload))
        : conds.some((c) => this.evalCond(c, payload)));
    const grpMatches =
      !grps.length ||
      (filter.logic === 'AND'
        ? grps.every((g) => this.evalGroup(g, payload))
        : grps.some((g) => this.evalGroup(g, payload)));
    return filter.logic === 'AND' ? condMatches && grpMatches : condMatches || grpMatches;
  }
  private evalGroup(group: OutboundWebhookFilterGroup, payload: Record<string, unknown>): boolean {
    if (!group.conditions.length) return true;
    return group.logic === 'AND'
      ? group.conditions.every((c) => this.evalCond(c, payload))
      : group.conditions.some((c) => this.evalCond(c, payload));
  }
  private evalCond(c: OutboundWebhookFilterCondition, payload: Record<string, unknown>): boolean {
    if (!c.field) return true;
    const actual = this.readDot(payload, c.field);
    const expected = c.value;
    switch (c.operator) {
      case 'EXISTS':
        return actual !== undefined && actual !== null;
      case 'NOTEXISTS':
        return actual === undefined || actual === null;
      case 'EQ':
        return String(actual).toLowerCase() === String(expected).toLowerCase();
      case 'NEQ':
        return String(actual).toLowerCase() !== String(expected).toLowerCase();
      case 'CONTAINS':
        return actual ? String(actual).includes(String(expected)) : false;
      case 'STARTSWITH':
        return actual ? String(actual).startsWith(String(expected)) : false;
      case 'GT':
        return Number(actual) > Number(expected);
      case 'GTE':
        return Number(actual) >= Number(expected);
      case 'LT':
        return Number(actual) < Number(expected);
      case 'LTE':
        return Number(actual) <= Number(expected);
      case 'IN': {
        const parts = String(expected)
          .split(',')
          .map((s) => s.trim().toLowerCase());
        return parts.includes(String(actual).toLowerCase());
      }
      case 'NOTIN': {
        const parts = String(expected)
          .split(',')
          .map((s) => s.trim().toLowerCase());
        return !parts.includes(String(actual).toLowerCase());
      }
      default:
        return true;
    }
  }
  private readDot(obj: Record<string, unknown>, path: string): unknown {
    return path.split('.').reduce((acc: unknown, part: string) => {
      return acc && typeof acc === 'object' ? (acc as Record<string, unknown>)[part] : undefined;
    }, obj);
  }
}
