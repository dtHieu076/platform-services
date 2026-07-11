import {
  Component,
  OnInit,
  OnDestroy,
  signal,
  computed,
  inject,
  effect,
  ViewChild,
  ElementRef,
  AfterViewInit,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  FormBuilder,
  FormGroup,
  Validators,
  AbstractControl,
  ValidationErrors,
  ReactiveFormsModule,
  FormsModule,
} from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { Subject, takeUntil } from 'rxjs';

import { ProcessInstanceDetailActions } from '../store/process-instance-detail.action';
import { ProcessInstanceDetailState } from '../types/process-instance-detail.state';
import { ProcessInstanceDetailTab } from '../store/process-instance-detail.action';
import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';

@Component({
  selector: 'app-process-instance-detail',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
    RouterLink,
    DateRelativePipe,
  ],
  templateUrl: './process-instance-detail.component.html',
  styleUrl: './process-instance-detail.component.scss',
})
export class ProcessInstanceDetailComponent
  implements OnInit, OnDestroy, AfterViewInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly store = inject(
    Store<{ processInstanceDetail: ProcessInstanceDetailState }>
  );
  private readonly fb = inject(FormBuilder);
  private readonly destroy$ = new Subject<void>();

  private readonly detailState = this.store.selectSignal(
    (s) => s.processInstanceDetail
  );

  @ViewChild('bpmnContainer') bpmnContainer?: ElementRef<HTMLDivElement>;

  // ==========================================================================
  // View selectors
  // ==========================================================================
  protected readonly load = computed(() => this.detailState()?.load);
  protected readonly status = computed(() => this.load()?.status || 'idle');
  protected readonly detail = computed(() => this.load()?.detail);
  protected readonly loadError = computed(() => this.load()?.error);

  protected readonly activeTab = computed(
    () => this.detailState()?.activeTab || 'overview'
  );

  // Suspend/Resume
  protected readonly suspendResumeUi = computed(
    () => this.detailState()?.suspendResume
  );
  protected readonly suspendResumeStatus = computed(
    () => this.suspendResumeUi()?.actionStatus || 'idle'
  );
  protected readonly suspendResumeError = computed(
    () => this.suspendResumeUi()?.actionError
  );

  // Terminate
  protected readonly terminateUi = computed(() => this.detailState()?.terminate);
  protected readonly showTerminateModal = computed(
    () => !!this.terminateUi()?.modalOpen
  );
  protected readonly terminateStatus = computed(
    () => this.terminateUi()?.actionStatus || 'idle'
  );
  protected readonly terminateError = computed(
    () => this.terminateUi()?.actionError
  );

  // Update Variable
  protected readonly updateVarUi = computed(
    () => this.detailState()?.updateVariable
  );
  protected readonly showUpdateVarModal = computed(
    () => !!this.updateVarUi()?.modalOpen
  );
  protected readonly updateVarStatus = computed(
    () => this.updateVarUi()?.actionStatus || 'idle'
  );
  protected readonly updateVarError = computed(
    () => this.updateVarUi()?.actionError
  );

  // Move Token
  protected readonly moveTokenUi = computed(() => this.detailState()?.moveToken);
  protected readonly showMoveTokenModal = computed(
    () => !!this.moveTokenUi()?.modalOpen
  );
  protected readonly moveTokenStatus = computed(
    () => this.moveTokenUi()?.actionStatus || 'idle'
  );
  protected readonly moveTokenError = computed(
    () => this.moveTokenUi()?.actionError
  );
  protected readonly targetElements = computed(
    () => this.moveTokenUi()?.targetElements ?? []
  );
  protected readonly targetElementsStatus = computed(
    () => this.moveTokenUi()?.targetElementsStatus ?? 'idle'
  );

  // BPMN
  protected readonly bpmnUi = computed(() => this.detailState()?.bpmn);
  protected readonly bpmnStatus = computed(
    () => this.bpmnUi()?.status || 'idle'
  );
  protected readonly bpmnXml = computed(() => this.bpmnUi()?.xml);
  protected readonly bpmnError = computed(() => this.bpmnUi()?.error);

  // Summary polling
  protected readonly pollingUi = computed(
    () => this.detailState()?.summaryPolling
  );
  protected readonly isPolling = computed(() => !!this.pollingUi()?.polling);
  protected readonly lastSummary = computed(() => this.pollingUi()?.lastSummary);

  // ==========================================================================
  // Local state
  // ==========================================================================
  protected readonly instanceId = signal<string>('');

  // ==========================================================================
  // Forms
  // ==========================================================================
  protected readonly terminateForm: FormGroup;
  protected readonly updateVarForm: FormGroup;
  protected readonly moveTokenForm: FormGroup;

  // ==========================================================================
  // Tab visibility handler
  // ==========================================================================
  private readonly onVisibilityChange = () => {
    if (typeof document === 'undefined') return;
    this.store.dispatch(
      ProcessInstanceDetailActions.tabVisibilityChanged({
        hidden: document.hidden,
      })
    );
  };

  constructor() {
    this.terminateForm = this.fb.group({
      reason: ['', [Validators.required, Validators.minLength(10)]],
      notifyActiveWorkers: [true],
      confirmChecked: [false, Validators.requiredTrue],
      confirmedInstanceId: ['', Validators.required],
    });

    this.updateVarForm = this.fb.group({
      variableName: ['', Validators.required],
      newValueJson: ['', [Validators.required, this.jsonValidator]],
      scopeElementInstanceKey: [null],
      reason: ['', [Validators.required, Validators.minLength(10)]],
      confirmChecked: [false, Validators.requiredTrue],
      confirmedInstanceId: ['', Validators.required],
      variableType: [null],
    });

    this.moveTokenForm = this.fb.group({
      fromElementInstanceKey: [null, Validators.required],
      fromElementId: ['', Validators.required],
      toElementId: ['', Validators.required],
      cancelCurrentToken: [true],
      reason: ['', [Validators.required, Validators.minLength(10)]],
      confirmChecked: [false, Validators.requiredTrue],
      confirmedInstanceId: ['', Validators.required],
    });

    // Reactive prefill khi mở modal Update Variable
    effect(() => {
      const ui = this.updateVarUi();
      if (ui?.modalOpen) {
        this.updateVarForm.patchValue(
          {
            variableName: ui.prefillVariableName ?? '',
            newValueJson: '',
            scopeElementInstanceKey: ui.prefillScopeElementInstanceKey,
            reason: '',
            confirmChecked: false,
            confirmedInstanceId: '',
            variableType: ui.prefillVariableType,
          },
          { emitEvent: false }
        );
      }
    });

    // Reactive prefill khi mở modal Move Token
    effect(() => {
      const ui = this.moveTokenUi();
      if (ui?.modalOpen) {
        this.moveTokenForm.patchValue(
          {
            fromElementInstanceKey: ui.prefillFromElementInstanceKey,
            fromElementId: ui.prefillFromElementId ?? '',
            toElementId: ui.prefillToElementId ?? '',
            cancelCurrentToken: true,
            reason: '',
            confirmChecked: false,
            confirmedInstanceId: '',
          },
          { emitEvent: false }
        );
      }
    });

    // Reactive reset form Terminate khi mở modal
    effect(() => {
      if (this.terminateUi()?.modalOpen) {
        this.terminateForm.reset({
          reason: '',
          notifyActiveWorkers: true,
          confirmChecked: false,
          confirmedInstanceId: '',
        });
      }
    });
  }

  // ==========================================================================
  // Lifecycle
  // ==========================================================================
  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id') || '';
    this.instanceId.set(id);

    this.store.dispatch(
      ProcessInstanceDetailActions.loadDetail({
        id,
        includeVariables: true,
        includeActiveElements: true,
      })
    );

    // Page Visibility API — dispatch cho effect start/stop polling
    if (typeof document !== 'undefined') {
      document.addEventListener('visibilitychange', this.onVisibilityChange);
    }
  }

  ngAfterViewInit(): void {
    // Placeholder: khi bpmnXml có, sẽ render vào #bpmnContainer.
    // Tích hợp bpmn-js sẽ được inject qua ViewChild ở đây.
    // Effect dưới cập nhật container khi xml đổi hoặc tab đổi.
    effect(() => {
      const xml = this.bpmnXml();
      const tab = this.activeTab();
      if (xml && tab === 'diagram' && this.bpmnContainer) {
        this.renderBpmnPlaceholder(xml);
      }
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();

    if (typeof document !== 'undefined') {
      document.removeEventListener('visibilitychange', this.onVisibilityChange);
    }

    this.store.dispatch(ProcessInstanceDetailActions.stopSummaryPolling());
    this.store.dispatch(ProcessInstanceDetailActions.reset());
  }

  // ==========================================================================
  // Load / Retry
  // ==========================================================================
  protected onRetry(): void {
    this.store.dispatch(ProcessInstanceDetailActions.retryLoadDetail());
  }

  protected onRefresh(): void {
    this.store.dispatch(ProcessInstanceDetailActions.refreshDetail());
  }

  // ==========================================================================
  // Tab navigation
  // ==========================================================================
  protected setActiveTab(tab: ProcessInstanceDetailTab): void {
    this.store.dispatch(ProcessInstanceDetailActions.setActiveTab({ tab }));
  }

  // ==========================================================================
  // US-014: Suspend / Resume
  // ==========================================================================
  protected onSuspend(): void {
    this.store.dispatch(
      ProcessInstanceDetailActions.suspend({ id: this.instanceId() })
    );
  }

  protected onResume(): void {
    this.store.dispatch(
      ProcessInstanceDetailActions.resume({ id: this.instanceId() })
    );
  }

  // ==========================================================================
  // US-015: Terminate
  // ==========================================================================
  protected openTerminateModal(): void {
    this.store.dispatch(ProcessInstanceDetailActions.openTerminateModal());
  }

  protected closeTerminateModal(): void {
    this.store.dispatch(ProcessInstanceDetailActions.closeTerminateModal());
  }

  protected terminateInstanceIdMismatch(): boolean {
    const typed = this.terminateForm.get('confirmedInstanceId')?.value || '';
    return !!typed && typed !== this.instanceId();
  }

  protected onTerminateSubmit(): void {
    if (this.terminateForm.invalid) return;
    if (this.terminateInstanceIdMismatch()) return;

    const v = this.terminateForm.value;
    this.store.dispatch(
      ProcessInstanceDetailActions.terminate({
        id: this.instanceId(),
        reason: v.reason,
        notifyActiveWorkers: v.notifyActiveWorkers,
        confirmedInstanceId: v.confirmedInstanceId,
      })
    );
  }

  // ==========================================================================
  // US-017: Update Variable
  // ==========================================================================
  protected openUpdateVarModal(
    variableName?: string,
    scopeElementInstanceKey?: number,
    variableType?: string
  ): void {
    this.store.dispatch(
      ProcessInstanceDetailActions.openUpdateVariableModal({
        variableName,
        scopeElementInstanceKey,
        variableType,
      })
    );
  }

  protected closeUpdateVarModal(): void {
    this.store.dispatch(ProcessInstanceDetailActions.closeUpdateVariableModal());
  }

  protected updateVarInstanceIdMismatch(): boolean {
    const typed = this.updateVarForm.get('confirmedInstanceId')?.value || '';
    return !!typed && typed !== this.instanceId();
  }

  protected onUpdateVarSubmit(): void {
    if (this.updateVarForm.invalid) return;
    if (this.updateVarInstanceIdMismatch()) return;

    const v = this.updateVarForm.value;
    let newValue: any;
    try {
      newValue = JSON.parse(v.newValueJson);
    } catch {
      return;
    }

    this.store.dispatch(
      ProcessInstanceDetailActions.updateVariable({
        id: this.instanceId(),
        variableName: v.variableName,
        newValue,
        scopeElementInstanceKey: v.scopeElementInstanceKey || undefined,
        reason: v.reason,
        confirm: true,
        confirmedInstanceId: v.confirmedInstanceId,
        variableType: v.variableType || undefined,
      })
    );
  }

  // ==========================================================================
  // US-018: Move Token
  // ==========================================================================
  protected openMoveTokenModal(
    fromElementInstanceKey: number,
    fromElementId: string,
    toElementId?: string
  ): void {
    this.store.dispatch(
      ProcessInstanceDetailActions.openMoveTokenModal({
        fromElementInstanceKey,
        fromElementId,
        toElementId,
      })
    );
  }

  protected closeMoveTokenModal(): void {
    this.store.dispatch(ProcessInstanceDetailActions.closeMoveTokenModal());
  }

  protected moveTokenInstanceIdMismatch(): boolean {
    const typed = this.moveTokenForm.get('confirmedInstanceId')?.value || '';
    return !!typed && typed !== this.instanceId();
  }

  protected onMoveTokenSubmit(): void {
    if (this.moveTokenForm.invalid) return;
    if (this.moveTokenInstanceIdMismatch()) return;

    const v = this.moveTokenForm.value;
    this.store.dispatch(
      ProcessInstanceDetailActions.moveToken({
        id: this.instanceId(),
        fromElementInstanceKey: v.fromElementInstanceKey,
        fromElementId: v.fromElementId,
        toElementId: v.toElementId,
        cancelCurrentToken: v.cancelCurrentToken,
        reason: v.reason,
        confirm: true,
        confirmedInstanceId: v.confirmedInstanceId,
      })
    );
  }

  // ==========================================================================
  // US-019 MR: BPMN Diagram
  // ==========================================================================
  protected onSelectBpmnElement(elementId: string, elementName?: string): void {
    this.store.dispatch(
      ProcessInstanceDetailActions.selectBPMNElement({ elementId, elementName })
    );
  }

  private renderBpmnPlaceholder(xml: string): void {
    // Placeholder rendering — trong production sẽ dùng bpmn-js.
    // Component chỉ lưu XML để component-tự-viết hoặc lib khác render.
    // Ở đây hiển thị textarea readonly + list active elements để user click.
    if (!this.bpmnContainer) return;
    // Không thao tác DOM trực tiếp — render thông qua template bên dưới.
  }

  // ==========================================================================
  // Guards for action bar visibility (BR-013)
  // ==========================================================================
  protected canSuspend(): boolean {
    return this.detail()?.status === 'running';
  }

  protected canResume(): boolean {
    return this.detail()?.status === 'suspended';
  }

  protected canTerminate(): boolean {
    const s = this.detail()?.status;
    return s === 'running' || s === 'suspended' || s === 'incident';
  }

  protected canOverride(): boolean {
    const s = this.detail()?.status;
    // US-017 MỚI: cho phép ở incident nếu là business error (FE hiển thị nút,
    // BE là nơi enforce business/technical error nếu cần).
    return s === 'running' || s === 'suspended' || s === 'incident';
  }

  protected canMoveToken(): boolean {
    return this.canOverride();
  }

  // ==========================================================================
  // Helpers
  // ==========================================================================
  protected statusVariant(
    status: string
  ): 'success' | 'warning' | 'danger' | 'info' | 'neutral' {
    switch (status) {
      case 'running':
        return 'success';
      case 'suspended':
        return 'warning';
      case 'completed':
        return 'info';
      case 'terminated':
      case 'incident':
        return 'danger';
      default:
        return 'neutral';
    }
  }

  protected statusLabel(status: string): string {
    switch (status) {
      case 'running':
        return '🟢 Đang chạy';
      case 'suspended':
        return '⏸ Tạm dừng';
      case 'completed':
        return '✅ Hoàn tất';
      case 'terminated':
        return '⛔ Đã hủy';
      case 'incident':
        return '⚠️ Sự cố';
      default:
        return status;
    }
  }

  protected formatValue(value: any): string {
    if (value === null || value === undefined) return '—';
    if (typeof value === 'object') return JSON.stringify(value);
    return String(value);
  }

  protected isElementActive(elementId: string): boolean {
    return !!this.detail()?.activeElements?.some(
      (el: any) => el.elementId === elementId
    );
  }

  private jsonValidator(control: AbstractControl): ValidationErrors | null {
    if (!control.value) return null;
    try {
      JSON.parse(control.value);
      return null;
    } catch {
      return { invalidJson: true };
    }
  }
}