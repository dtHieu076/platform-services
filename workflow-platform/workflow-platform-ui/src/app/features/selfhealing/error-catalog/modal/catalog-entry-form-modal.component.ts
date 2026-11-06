import { ChangeDetectionStrategy, Component, computed, effect, inject, input, output, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

import { UserResponse } from '../../../../features/user/models';
import { EntityPickerComponent } from '../../../../share/ui/entity-picker/entity-picker.component';
import type {
  ErrorCatalogEntry,
  FailureSeverity,
  MatchCondition,
  MatchField,
  MatchOperator,
  AutoPolicy,
  CatalogScope,
  CatalogSource,
  RemediationActionType,
} from '../../models';
import type { ErrorCatalogWritePayload } from '../../services/error-catalog.service';

@Component({
  selector: 'app-catalog-entry-form-modal',
  standalone: true,
  imports: [ReactiveFormsModule, TranslatePipe, EntityPickerComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './catalog-entry-form-modal.component.html',
  styleUrl: './catalog-entry-form-modal.component.scss',
})
export class CatalogEntryFormModalComponent {
  private readonly fb = inject(FormBuilder);

  readonly mode = input.required<'create' | 'edit'>();
  readonly entry = input<ErrorCatalogEntry | null>(null);
  readonly users = input<readonly UserResponse[]>([]);
  readonly loading = input<boolean>(false);
  readonly errorMessage = input<string | null>(null);

  readonly close = output<void>();
  readonly submit = output<Partial<ErrorCatalogWritePayload>>();

  protected readonly scopes: readonly CatalogScope[] = ['PROCESS', 'JOB_TYPE'];
  protected readonly severities: readonly FailureSeverity[] = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
  protected readonly sources: readonly CatalogSource[] = ['MANUAL', 'AI_SUGGESTED'];
  protected readonly actions: readonly RemediationActionType[] = [
    'RETRY',
    'RESOLVE_WITH_VARIABLE',
    'CANCEL_INSTANCE',
    'MODIFY_TOKEN',
    'COMPENSATION',
    'CUSTOM_WEBHOOK',
    'ESCALATE',
  ];

  protected readonly conditionsJson = signal('[]');
  protected readonly conditionsError = signal<string | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    code: ['', [Validators.required, Validators.maxLength(120)]],
    scope: ['PROCESS' as CatalogScope, Validators.required],
    scopeRef: [''],
    businessMeaning: ['', [Validators.required, Validators.maxLength(2000)]],
    ownerId: [null as string | null],
    severity: ['MEDIUM' as FailureSeverity, Validators.required],
    slaHours: [24 as number | null],
    handlingPlan: [''],
    source: ['MANUAL' as CatalogSource, Validators.required],
    // auto policy
    autoEnabled: [false],
    minConfidence: [0.8],
    maxBlastRadius: [5],
    maxAttempts: [3],
  });

  protected readonly selectedActions = signal<Set<RemediationActionType>>(new Set());
  protected readonly userLabel = (u: UserResponse): string =>
    u.displayName?.trim() || u.email?.trim() || u.id || 'Unknown';
  protected readonly userId = (u: UserResponse) => u.id;

  protected readonly titleKey = computed(() =>
    this.mode() === 'create' ? 'selfhealing.catalog.form.createTitle' : 'selfhealing.catalog.form.editTitle',
  );

  constructor() {
    effect(() => {
      const e = this.entry();
      if (e) {
        this.form.patchValue({
          code: e.code,
          scope: e.scope,
          scopeRef: e.scopeRef ?? '',
          businessMeaning: e.businessMeaning,
          ownerId: e.ownerId,
          severity: e.severity,
          slaHours: e.slaHours ?? 24,
          handlingPlan: e.handlingPlan ?? '',
          source: e.source,
          autoEnabled: e.autoPolicy?.enabled ?? false,
          minConfidence: e.autoPolicy?.minConfidence ?? 0.8,
          maxBlastRadius: e.autoPolicy?.maxBlastRadius ?? 5,
          maxAttempts: e.autoPolicy?.maxAttempts ?? 3,
        });
        this.conditionsJson.set(JSON.stringify(e.matchConditions, null, 2));
        this.selectedActions.set(new Set(e.autoPolicy?.allowedActions ?? []));
      } else {
        this.conditionsJson.set('[]');
        this.selectedActions.set(new Set());
      }
    });
  }

  protected onToggleAction(a: RemediationActionType): void {
    this.selectedActions.update((s) => {
      const next = new Set(s);
      if (next.has(a)) next.delete(a);
      else next.add(a);
      return next;
    });
  }

  protected isActionSelected(a: RemediationActionType): boolean {
    return this.selectedActions().has(a);
  }

  protected onConditionsChange(value: string): void {
    this.conditionsJson.set(value);
    this.conditionsError.set(null);
  }

  protected onClose(): void {
    this.close.emit();
  }

  protected onSubmit(): void {
    if (this.form.invalid) return;

    let matchConditions: MatchCondition[];
    try {
      const parsed = JSON.parse(this.conditionsJson() || '[]');
      if (!Array.isArray(parsed)) throw new Error('not array');
      matchConditions = parsed as MatchCondition[];
    } catch {
      this.conditionsError.set('JSON không hợp lệ (phải là mảng MatchCondition)');
      return;
    }

    const v = this.form.getRawValue();
    const autoPolicy: AutoPolicy | null = v.autoEnabled
      ? {
          enabled: true,
          minConfidence: v.minConfidence,
          maxBlastRadius: v.maxBlastRadius,
          allowedActions: Array.from(this.selectedActions()),
          maxAttempts: v.maxAttempts,
        }
      : null;

    this.submit.emit({
      code: v.code.trim(),
      scope: v.scope,
      scopeRef: v.scopeRef.trim() || null,
      matchConditions,
      businessMeaning: v.businessMeaning.trim(),
      ownerId: v.ownerId,
      severity: v.severity,
      slaHours: v.slaHours,
      handlingPlan: v.handlingPlan.trim() || null,
      autoPolicy,
      source: v.source,
    });
  }
}
