import {
  ChangeDetectionStrategy,
  Component,
  HostListener,
  OnInit,
  OnDestroy,
  computed,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  AbstractControl,
  FormBuilder,
  FormGroup,
  FormsModule,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { Store } from '@ngrx/store';
import { BpmnViewerComponent } from '../../../../share/ui/bpmn-viewer/bpmn-viewer.component';
import { JobService } from '../../../task/services/job.service';
import { ActiveElement, ElementHistoryItem } from '../../models';
import { JobResponse } from '../../models/jobResponse';
import { ProcessInstanceDetailActions, ProcessInstanceDetailTab } from '../store/process-instance-detail.action';
import { ProcessInstanceDetailState } from '../types/process-instance-detail.state';
import { LinkToDiagramService } from '../timeline/link-to-diagram.service';
import { ElementHoverTooltipComponent } from './element-inspector/element-hover-tooltip.component';
import { ElementInspectorComponent } from './element-inspector/element-inspector.component';
import { HeroProgressStep, InstanceHeroComponent } from './hero/instance-hero.component';
import { DataTabComponent } from './tabs/data-tab.component';
import { StoryTabComponent } from './tabs/story-tab.component';
import { ProblemsTabComponent } from './tabs/problems-tab.component';
import { ProcessInstanceRealtimeStore } from '../../process-instance-realtime.store';

@Component({
  selector: 'app-process-instance-detail',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
    BpmnViewerComponent,
    ElementInspectorComponent,
    ElementHoverTooltipComponent,
    InstanceHeroComponent,
    StoryTabComponent,
    DataTabComponent,
    ProblemsTabComponent,
  ],
  templateUrl: './process-instance-detail.component.html',
  styleUrl: './process-instance-detail.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProcessInstanceDetailComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly store = inject(Store<{ processInstanceDetail: ProcessInstanceDetailState }>);
  private readonly fb = inject(FormBuilder);
  private readonly realtimeStore = inject(ProcessInstanceRealtimeStore);
  private readonly linkToDiagram = inject(LinkToDiagramService);
  private readonly jobService = inject(JobService);

  /** Tham chiếu viewer để reset viewport khi thoát fullscreen. */
  private readonly bpmnViewerRef = viewChild(BpmnViewerComponent);

  // ==========================================================================
  // LOCAL UI STATE
  // ==========================================================================
  protected readonly instanceId = signal<string>('');
  protected readonly isBpmnFullscreen = signal(false);
  protected readonly hoveredElementId = signal<string | null>(null);
  protected readonly hoverPosition = signal({ x: 0, y: 0 });
  protected readonly jobsHistory = signal<JobResponse[]>([]);

  // ==========================================================================
  // STORE SELECTORS — Root
  // ==========================================================================
  private readonly detailState = this.store.selectSignal((s) => s.processInstanceDetail);
  private readonly updateVarModalState = this.store.selectSignal(
    (s: { processInstanceDetail: ProcessInstanceDetailState }) => s.processInstanceDetail.updateVariable,
  );
  private readonly moveTokenModalState = this.store.selectSignal(
    (s: { processInstanceDetail: ProcessInstanceDetailState }) => s.processInstanceDetail.moveToken,
  );
  private readonly terminateModalState = this.store.selectSignal(
    (s: { processInstanceDetail: ProcessInstanceDetailState }) => s.processInstanceDetail.terminate,
  );

  // Load / detail / error
  protected readonly load = computed(() => this.detailState()?.load);
  protected readonly status = computed(() => this.load()?.status || 'idle');
  protected readonly detail = computed(() => this.load()?.detail);
  protected readonly loadError = computed(() => this.load()?.error);

  protected readonly activeTab = computed(() => this.detailState()?.activeTab || 'story');

  // Suspend / Resume
  protected readonly suspendResumeStatus = computed(() => this.detailState()?.suspendResume?.actionStatus || 'idle');

  // Terminate
  protected readonly showTerminateModal = computed(() => !!this.detailState()?.terminate?.modalOpen);
  protected readonly terminateStatus = computed(() => this.detailState()?.terminate?.actionStatus || 'idle');
  protected readonly terminateError = computed(() => this.detailState()?.terminate?.actionError);

  // Update Variable
  protected readonly showUpdateVarModal = computed(() => !!this.detailState()?.updateVariable?.modalOpen);
  protected readonly updateVarStatus = computed(() => this.detailState()?.updateVariable?.actionStatus || 'idle');
  protected readonly updateVarError = computed(() => this.detailState()?.updateVariable?.actionError);

  // Move Token
  protected readonly showMoveTokenModal = computed(() => !!this.detailState()?.moveToken?.modalOpen);
  protected readonly moveTokenStatus = computed(() => this.detailState()?.moveToken?.actionStatus || 'idle');
  protected readonly moveTokenError = computed(() => this.detailState()?.moveToken?.actionError);
  protected readonly targetElements = computed(() => this.detailState()?.moveToken?.targetElements ?? []);
  protected readonly targetElementsStatus = computed(
    () => this.detailState()?.moveToken?.targetElementsStatus ?? 'idle',
  );

  // BPMN Diagram
  protected readonly bpmnStatus = computed(() => this.detailState()?.bpmn?.status || 'idle');
  protected readonly bpmnXml = computed(() => this.detailState()?.bpmn?.xml);
  protected readonly bpmnError = computed(() => this.detailState()?.bpmn?.error);

  // Realtime
  protected readonly realtimeState = computed(() => this.detailState()?.realtime);
  protected readonly realtimeConnected = computed(() => this.realtimeState()?.connected ?? false);

  protected readonly activeElementIds = computed<string[]>(() => {
    const rt = this.realtimeState();

    const httpActive: string[] = (this.detail()?.activeElements ?? [])
      .map((e: ActiveElement) => e.elementId)
      .filter((id: string | undefined): id is string => !!id);

    if (!rt) return httpActive;

    const rtActive: string[] = Array.from(rt.activeElementIds as Set<string>);
    return Array.from(new Set<string>([...httpActive, ...rtActive]));
  });

  protected readonly completedElementIds = computed<string[]>(() =>
    Array.from(this.realtimeState()?.completedElementIds ?? new Set<string>()),
  );

  protected readonly terminatedElementIds = computed<string[]>(() =>
    Array.from(this.realtimeState()?.terminatedElementIds ?? new Set<string>()),
  );

  protected readonly flashingElementIds = computed<string[]>(() =>
    Array.from(this.realtimeState()?.flashingElementIds ?? new Set<string>()),
  );

  // Element History / Inspector
  protected readonly elementHistory = computed(() => this.detailState()?.elementHistory?.elements ?? []);
  protected readonly elementHistoryStatus = computed(() => this.detailState()?.elementHistory?.status ?? 'idle');

  protected readonly selectedElementId = computed(() => this.detailState()?.selectedElementId ?? null);

  protected readonly selectedElementDetail = computed<ElementHistoryItem | null>(() => {
    const id = this.selectedElementId();
    if (!id) return null;
    return this.detailState()?.elementHistory?.elements?.find((el: ElementHistoryItem) => el.elementId === id) ?? null;
  });

  protected readonly hoveredElement = computed(() => {
    const id = this.hoveredElementId();
    if (!id) return null;
    return this.detailState()?.elementHistory?.elements?.find((el: ElementHistoryItem) => el.elementId === id) ?? null;
  });

  // Hero steps
  protected readonly heroSteps = computed<HeroProgressStep[]>(() => {
    const d = this.detail();
    if (!d) return [];

    const rt = this.realtimeState();
    const active = new Set(this.activeElementIds());
    const completed = new Set(this.completedElementIds());
    const terminated = new Set(this.terminatedElementIds());

    const instanceEnded = d.status === 'completed' || d.status === 'terminated';
    const finalState: HeroProgressStep['state'] = d.status === 'terminated' ? 'terminated' : 'completed';

    const byId = new Map<string, HeroProgressStep>();

    for (const h of this.elementHistory()) {
      if (!h.elementId) continue;
      if (h.elementType === 'SEQUENCE_FLOW') continue;

      const resolved: HeroProgressStep['state'] =
        instanceEnded && h.state === 'active'
          ? finalState
          : this.resolveHeroState(h.elementId, h.state, active, completed, terminated);

      byId.set(h.elementId, {
        elementId: h.elementId,
        elementName: h.elementName || h.elementId,
        state: resolved,
      });
    }

    for (const el of d.activeElements ?? []) {
      if (!el.elementId || byId.has(el.elementId)) continue;
      if (el.elementType === 'SEQUENCE_FLOW') continue;

      byId.set(el.elementId, {
        elementId: el.elementId,
        elementName: el.elementName || el.elementId,
        state: instanceEnded ? finalState : 'running',
      });
    }

    if (rt?.elementMeta) {
      for (const [elementId, meta] of rt.elementMeta) {
        if (byId.has(elementId)) continue;
        if (meta.type === 'SEQUENCE_FLOW') continue;

        const st: HeroProgressStep['state'] = instanceEnded
          ? finalState
          : active.has(elementId)
            ? 'running'
            : completed.has(elementId)
              ? 'completed'
              : terminated.has(elementId)
                ? 'terminated'
                : 'pending';

        byId.set(elementId, {
          elementId,
          elementName: meta.name || elementId,
          state: st,
        });
      }
    }

    return Array.from(byId.values());
  });

  // Problems
  protected readonly failedJobs = computed(() => this.jobsHistory().filter((j) => j.status === 'failed'));

  protected readonly adminActions = computed(() => (this.detailState() as any)?.adminActions ?? []);

  protected readonly problemsCount = computed(() => {
    const d = this.detail();
    if (!d) return 0;
    const incidents = d.openIncidents?.length ?? 0;
    const realtimeInc = this.realtimeState()?.recentIncidents?.length ?? 0;
    const failed = this.failedJobs().length;
    const admin = this.adminActions().length;
    return incidents + realtimeInc + failed + admin;
  });

  // ==========================================================================
  // FORMS
  // ==========================================================================
  protected readonly terminateForm: FormGroup;
  protected readonly updateVarForm: FormGroup;
  protected readonly moveTokenForm: FormGroup;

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

    this.registerModalPrefillEffects();
    this.registerTimelineLinkEffect();
  }

  /** Effect khởi tạo giá trị form mỗi khi mở modal tương ứng. */
  private registerModalPrefillEffects(): void {
    effect(() => {
      const ui = this.updateVarModalState();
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
          { emitEvent: false },
        );
      }
    });

    effect(() => {
      const ui = this.moveTokenModalState();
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
          { emitEvent: false },
        );
      }
    });

    effect(() => {
      if (this.terminateModalState()?.modalOpen) {
        this.terminateForm.reset({
          reason: '',
          notifyActiveWorkers: true,
          confirmChecked: false,
          confirmedInstanceId: '',
        });
      }
    });
  }

  /** Effect lắng nghe yêu cầu highlight element từ Timeline → chuyển sang tab Story. */
  private registerTimelineLinkEffect(): void {
    effect(() => {
      const key = this.linkToDiagram.consume();
      if (key != null) {
        this.setActiveTab('story');
        const el = this.detail()?.activeElements?.find((e: ActiveElement) => e.elementInstanceKey === key);
        if (el?.elementId) {
          this.store.dispatch(ProcessInstanceDetailActions.selectDiagramElement({ elementId: el.elementId }));
        }
      }
    });
  }

  // ==========================================================================
  // LIFECYCLE
  // ==========================================================================
  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id') || '';
    this.instanceId.set(id);

    this.realtimeStore.connect(id);

    this.store.dispatch(
      ProcessInstanceDetailActions.loadDetail({
        id,
        includeVariables: true,
        includeActiveElements: true,
      }),
    );

    this.loadFinishedJobs(id);

    if (typeof document !== 'undefined') {
      document.addEventListener('visibilitychange', this.onVisibilityChange);
      document.addEventListener('fullscreenchange', this.onDocFullscreenChange);
    }
  }

  ngOnDestroy(): void {
    this.realtimeStore.disconnect();

    if (typeof document !== 'undefined') {
      document.removeEventListener('visibilitychange', this.onVisibilityChange);
      document.removeEventListener('fullscreenchange', this.onDocFullscreenChange);
    }

    this.store.dispatch(ProcessInstanceDetailActions.stopSummaryPolling());
    this.store.dispatch(ProcessInstanceDetailActions.reset());
  }

  /** Tải danh sách job đã kết thúc để feed tab Problems. */
  private loadFinishedJobs(id: string): void {
    if (!id) return;

    this.jobService
      .list({
        processInstanceId: id,
        status: ['completed', 'failed', 'cancelled'],
        page: 1,
        pageSize: 100,
      })
      .subscribe({
        next: (res) => this.jobsHistory.set(res.data ?? []),
        error: () => this.jobsHistory.set([]),
      });
  }

  // ==========================================================================
  // GLOBAL DOCUMENT LISTENERS
  // ==========================================================================
  private readonly onVisibilityChange = (): void => {
    if (typeof document === 'undefined') return;
    this.store.dispatch(
      ProcessInstanceDetailActions.tabVisibilityChanged({
        hidden: document.hidden,
      }),
    );
  };

  /**
   * Lắng nghe fullscreen của browser để:
   *  - Cập nhật signal `isBpmnFullscreen` cho template.
   *  - Reset viewport BPMN khi vừa thoát fullscreen (container đổi kích thước).
   */
  private readonly onDocFullscreenChange = (): void => {
    const isFs = !!document.fullscreenElement;
    const wasFs = this.isBpmnFullscreen();
    this.isBpmnFullscreen.set(isFs);

    if (wasFs && !isFs) {
      // Chờ 2 frame để DOM ổn định sau khi thoát fullscreen.
      requestAnimationFrame(() => {
        requestAnimationFrame(() => {
          this.bpmnViewerRef()?.resetViewport();
        });
      });
    }
  };

  /** Nhấn ESC để thoát fullscreen. */
  @HostListener('document:keydown.escape')
  protected onEscapeFullscreen(): void {
    if (typeof document === 'undefined') return;
    if (this.isBpmnFullscreen() && document.fullscreenElement) {
      void document.exitFullscreen();
    }
  }

  // ==========================================================================
  // FULLSCREEN — Diagram
  // ==========================================================================
  protected async toggleDiagramFullscreen(): Promise<void> {
    if (typeof document === 'undefined') return;

    const layoutEl = document.querySelector<HTMLElement>('.diagram-layout');
    if (!layoutEl) return;

    try {
      if (document.fullscreenElement === layoutEl) {
        await document.exitFullscreen();
        return;
      }

      if (document.fullscreenElement) {
        await document.exitFullscreen();
      }

      await layoutEl.requestFullscreen({ navigationUI: 'hide' });
    } catch (err) {
      console.error('Không thể bật/tắt toàn màn hình diagram', err);
    }
  }

  // ==========================================================================
  // LOAD / RETRY
  // ==========================================================================
  protected onRetry(): void {
    this.store.dispatch(ProcessInstanceDetailActions.retryLoadDetail());
  }

  // ==========================================================================
  // TAB NAVIGATION
  // ==========================================================================
  protected setActiveTab(tab: ProcessInstanceDetailTab): void {
    this.store.dispatch(ProcessInstanceDetailActions.setActiveTab({ tab }));
  }

  // ==========================================================================
  // HERO CALLBACKS
  // ==========================================================================
  protected onHeroStepClick(elementId: string): void {
    this.store.dispatch(ProcessInstanceDetailActions.selectDiagramElement({ elementId }));
  }

  protected onHeroRefresh(): void {
    this.store.dispatch(ProcessInstanceDetailActions.refreshDetail());
  }

  protected onHeroSuspend(): void {
    this.store.dispatch(ProcessInstanceDetailActions.suspend({ id: this.instanceId() }));
  }

  protected onHeroResume(): void {
    this.store.dispatch(ProcessInstanceDetailActions.resume({ id: this.instanceId() }));
  }

  protected onHeroTerminate(): void {
    this.openTerminateModal();
  }

  protected onHeroOpenVariableModal(): void {
    this.openUpdateVarModal();
  }

  // ==========================================================================
  // TERMINATE (US-015)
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
      }),
    );
  }

  // ==========================================================================
  // UPDATE VARIABLE (US-017)
  // ==========================================================================
  protected openUpdateVarModal(variableName?: string, scopeElementInstanceKey?: number, variableType?: string): void {
    this.store.dispatch(
      ProcessInstanceDetailActions.openUpdateVariableModal({
        variableName,
        scopeElementInstanceKey,
        variableType,
      }),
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
      }),
    );
  }

  // ==========================================================================
  // MOVE TOKEN (US-018)
  // ==========================================================================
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
      }),
    );
  }

  // ==========================================================================
  // DIAGRAM / BPMN / INSPECTOR (US-019 MR)
  // ==========================================================================
  protected onBpmnElementClick(elementId: string): void {
    this.store.dispatch(ProcessInstanceDetailActions.selectDiagramElement({ elementId }));
  }

  protected onCloseInspector(): void {
    this.store.dispatch(ProcessInstanceDetailActions.selectDiagramElement({ elementId: null }));
  }

  protected onViewInStoryTab(): void {
    this.setActiveTab('story');
  }

  protected onElementHover(event: { elementId: string; x: number; y: number } | null): void {
    if (!event) {
      this.hoveredElementId.set(null);
      return;
    }
    this.hoveredElementId.set(event.elementId);
    this.hoverPosition.set({ x: event.x, y: event.y });
  }

  // ==========================================================================
  // GUARDS FOR ACTION BAR VISIBILITY (BR-013)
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
    return s === 'running' || s === 'suspended' || s === 'incident';
  }

  // ==========================================================================
  // VALIDATORS / HELPERS
  // ==========================================================================
  private jsonValidator(control: AbstractControl): ValidationErrors | null {
    if (!control.value) return null;
    try {
      JSON.parse(control.value);
      return null;
    } catch {
      return { invalidJson: true };
    }
  }

  private resolveHeroState(
    elementId: string,
    httpState: string | undefined,
    active: Set<string>,
    completed: Set<string>,
    terminated: Set<string>,
  ): HeroProgressStep['state'] {
    if (active.has(elementId)) return 'running';
    if (completed.has(elementId)) return 'completed';
    if (terminated.has(elementId)) return 'terminated';
    if (httpState === 'active') return 'running';
    if (httpState === 'completed') return 'completed';
    if (httpState === 'terminated') return 'terminated';
    return 'pending';
  }
}
