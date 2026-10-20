import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Store } from '@ngrx/store';

import { SharedCacheService } from '../../../../../core/cache/shared-cache.service';
import { ProcessDefinitionService } from '../../../../process-definition/public-api';
import { EnvContextService } from '../../../../../core/context/env-context.service';

import { WebhookActionType } from '../../../models';
import { EndpointWizardActions } from '../../store/endpoint-wizard.action';
import { selectEndpointWizardState } from '../../store/endpoint-wizard.reducer';

interface ProcessOption {
  readonly processKey: string;
  readonly processName: string;
}

@Component({
  selector: 'app-step-basic-info',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './step-basic-info.component.html',
  styleUrl: './step-basic-info.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StepBasicInfoComponent implements OnInit {
  private readonly store = inject(Store);
  private readonly fb = inject(FormBuilder);

  // ✅ private -> protected (template gọi cache.teams())
  protected readonly cache = inject(SharedCacheService);

  private readonly processDefinitionApi = inject(ProcessDefinitionService);
  private readonly env = inject(EnvContextService);

  private readonly state = this.store.selectSignal(selectEndpointWizardState);

  // ============================================================
  // Signals cho template
  // ============================================================
  protected readonly draft = computed(() => this.state()?.draft);

  protected readonly actionType = computed<WebhookActionType | null>(() => this.state()?.draft.actionType ?? null);

  // ✅ GIỮ LẠI — template dùng ở L170 và L196
  protected readonly mappingRows = computed(() => this.state()?.draft.payloadMapping ?? []);

  // ============================================================
  // Form
  // ============================================================
  protected readonly form: FormGroup = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(255)]],
    description: ['', [Validators.maxLength(2000)]],
    checksumKey: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(500)]], // ← THÊM
    ownerTeamId: ['', Validators.required],
    actionType: ['' as WebhookActionType | '', Validators.required],
    targetProcessKey: [''],
    targetMessageName: ['', [Validators.maxLength(255)]],
    targetSignalName: ['', [Validators.maxLength(255)]],
    ipAllowlist: [''],
    rateLimitPerMin: [100, [Validators.required, Validators.min(1), Validators.max(100000)]],
  });

  // ✅ private -> protected (template dùng cho datalist autocomplete)
  protected processList: readonly ProcessOption[] = [];
  protected readonly showChecksumKey = signal(false);
  protected toggleChecksumKeyVisibility(): void {
    this.showChecksumKey.update((v) => !v);
  }

  ngOnInit(): void {
    // Hydrate form từ draft
    const d = this.draft();
    if (d) {
      this.form.patchValue(
        {
          name: d.name,
          description: d.description,
          checksumKey: d.checksumKey,
          ownerTeamId: d.ownerTeamId,
          actionType: d.actionType ?? '',
          targetProcessKey: d.targetProcessKey,
          targetMessageName: d.targetMessageName,
          targetSignalName: d.targetSignalName,
          ipAllowlist: d.ipAllowlist,
          rateLimitPerMin: d.rateLimitPerMin,
        },
        { emitEvent: false },
      );
    }

    this.cache.ensureTeams().subscribe();

    // Load process definitions để autocomplete targetProcessKey
    this.processDefinitionApi
      .processDefinitionList(this.env.current(), {
        page: 1,
        pageSize: 200,
        status: 'active',
        sortBy: 'name',
        sortDir: 'asc',
      })
      .subscribe({
        next: (res) => {
          this.processList = (res.data ?? []).map((pd) => ({
            processKey: pd.bpmnProcessId,
            processName: pd.name,
          }));
        },
        error: () => {
          this.processList = [];
        },
      });
  }

  // ============================================================
  // Action type change
  // ============================================================

  protected onActionTypeChange(value: WebhookActionType): void {
    this.form.patchValue({ actionType: value });
    this.persistDraft();
  }

  // ============================================================
  // Payload mapping
  // ============================================================

  protected onAddMappingRow(): void {
    this.store.dispatch(EndpointWizardActions.addMappingRow());
  }

  protected onRemoveMappingRow(id: string): void {
    this.store.dispatch(EndpointWizardActions.removeMappingRow({ id }));
  }

  protected onMappingVariableChange(id: string, event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.store.dispatch(EndpointWizardActions.updateMappingRow({ id, variable: value }));
  }

  protected onMappingPathChange(id: string, event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.store.dispatch(EndpointWizardActions.updateMappingRow({ id, path: value }));
  }

  // ============================================================
  // Navigation
  // ============================================================

  protected onBack(): void {
    this.store.dispatch(EndpointWizardActions.previousStep());
  }

  protected onContinue(): void {
    this.persistDraft();
    if (!this.isStepValid()) return;
    this.store.dispatch(EndpointWizardActions.nextStep());
  }

  // ============================================================
  // Validation + persist
  // ============================================================

  private isStepValid(): boolean {
    const v = this.form.value;
    if (!v.name || !v.ownerTeamId || !v.actionType) return false;
    if (!v.checksumKey || String(v.checksumKey).trim().length < 8) return false;
    if (v.actionType === 'start_process' && !v.targetProcessKey) return false;
    if (v.actionType === 'correlate_message' && !v.targetMessageName) return false;
    if (v.actionType === 'broadcast_signal' && !v.targetSignalName) return false;
    return this.form.valid;
  }

  private persistDraft(): void {
    const v = this.form.getRawValue();
    this.store.dispatch(
      EndpointWizardActions.patchDraft({
        patch: {
          name: v.name,
          description: v.description ?? '',
          checksumKey: v.checksumKey ?? '',
          ownerTeamId: v.ownerTeamId,
          actionType: v.actionType || null,
          targetProcessKey: v.targetProcessKey ?? '',
          targetMessageName: v.targetMessageName ?? '',
          targetSignalName: v.targetSignalName ?? '',
          ipAllowlist: v.ipAllowlist ?? '',
          rateLimitPerMin: v.rateLimitPerMin ?? 100,
        },
      }),
    );
  }

  protected get showTargetProcess(): boolean {
    return this.actionType() === 'start_process';
  }
  protected get showTargetMessage(): boolean {
    return this.actionType() === 'correlate_message';
  }
  protected get showTargetSignal(): boolean {
    return this.actionType() === 'broadcast_signal';
  }
}
