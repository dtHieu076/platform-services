import {
  Component,
  DestroyRef,
  HostListener,
  Injector,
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
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { Subject } from 'rxjs';
import { FEATURE_FLAGS } from '../../../../core/feature-flags/feature-flag.token';
import { BpmnViewerComponent } from '../../../../share/ui/bpmn-viewer/bpmn-viewer.component';
import { JobService } from '../../../task/services/job.service';
import { ActiveElement, ElementHistoryItem, VariableItem } from '../../models';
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
})
export class ProcessInstanceDetailComponent implements OnInit, OnDestroy {
  // ==========================================================================
  // 1. DEPENDENCY INJECTION
  // ==========================================================================
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly store = inject(Store<{ processInstanceDetail: ProcessInstanceDetailState }>);
  private readonly fb = inject(FormBuilder);
  private readonly injector = inject(Injector);
  private readonly destroyRef = inject(DestroyRef);
  private readonly realtimeStore = inject(ProcessInstanceRealtimeStore);
  private readonly flags = inject(FEATURE_FLAGS);
  private readonly linkToDiagram = inject(LinkToDiagramService);
  private readonly jobService = inject(JobService);

  /** Tham chiếu viewer để reset viewport khi thoát fullscreen. */
  private readonly bpmnViewerRef = viewChild(BpmnViewerComponent);

  /** Dùng để hủy subscription không thuộc Angular lifecycle. */
  private readonly destroy$ = new Subject<void>();

  /** Root state slice của trang. */
  private readonly detailState = this.store.selectSignal((s) => s.processInstanceDetail);

  // ==========================================================================
  // 2. LOCAL UI STATE (signals)
  // ==========================================================================
  protected readonly instanceId = signal<string>('');

  /** Fullscreen của vùng Diagram (bao gồm cả diagram + inspector). */
  protected readonly isBpmnFullscreen = signal(false);

  /** Element đang hover trên canvas. */
  protected readonly hoveredElementId = signal<string | null>(null);
  protected readonly hoverPosition = signal({ x: 0, y: 0 });

  /** Bộ lọc Jobs (active | history). */
  protected readonly jobsFilter = signal<'active' | 'history'>('active');
  protected readonly jobsHistoryStatus = signal<'idle' | 'loading' | 'succeeded' | 'failed'>('idle');
  protected readonly jobsHistory = signal<JobResponse[]>([]);

  // ==========================================================================
  // 3. STORE SELECTORS — Load / Detail / Error
  // ==========================================================================
  protected readonly load = computed(() => this.detailState()?.load);
  protected readonly status = computed(() => this.load()?.status || 'idle');
  protected readonly detail = computed(() => this.load()?.detail);
  protected readonly loadError = computed(() => this.load()?.error);

  protected readonly activeTab = computed(() => this.detailState()?.activeTab || 'story');
  // ==========================================================================
  // 5. STORE SELECTORS — Suspend / Resume
  // ==========================================================================
  protected readonly suspendResumeUi = computed(() => this.detailState()?.suspendResume);
  protected readonly suspendResumeStatus = computed(() => this.suspendResumeUi()?.actionStatus || 'idle');
  protected readonly suspendResumeError = computed(() => this.suspendResumeUi()?.actionError);

  // ==========================================================================
  // 6. STORE SELECTORS — Terminate
  // ==========================================================================
  protected readonly terminateUi = computed(() => this.detailState()?.terminate);
  protected readonly showTerminateModal = computed(() => !!this.terminateUi()?.modalOpen);
  protected readonly terminateStatus = computed(() => this.terminateUi()?.actionStatus || 'idle');
  protected readonly terminateError = computed(() => this.terminateUi()?.actionError);

  // ==========================================================================
  // 7. STORE SELECTORS — Update Variable
  // ==========================================================================
  protected readonly updateVarUi = computed(() => this.detailState()?.updateVariable);
  protected readonly showUpdateVarModal = computed(() => !!this.updateVarUi()?.modalOpen);
  protected readonly updateVarStatus = computed(() => this.updateVarUi()?.actionStatus || 'idle');
  protected readonly updateVarError = computed(() => this.updateVarUi()?.actionError);

  // ==========================================================================
  // 8. STORE SELECTORS — Move Token
  // ==========================================================================
  protected readonly moveTokenUi = computed(() => this.detailState()?.moveToken);
  protected readonly showMoveTokenModal = computed(() => !!this.moveTokenUi()?.modalOpen);
  protected readonly moveTokenStatus = computed(() => this.moveTokenUi()?.actionStatus || 'idle');
  protected readonly moveTokenError = computed(() => this.moveTokenUi()?.actionError);
  protected readonly targetElements = computed(() => this.moveTokenUi()?.targetElements ?? []);
  protected readonly targetElementsStatus = computed(() => this.moveTokenUi()?.targetElementsStatus ?? 'idle');

  // ==========================================================================
  // 9. STORE SELECTORS — BPMN Diagram
  // ==========================================================================
  protected readonly bpmnUi = computed(() => this.detailState()?.bpmn);
  protected readonly bpmnStatus = computed(() => this.bpmnUi()?.status || 'idle');
  protected readonly bpmnXml = computed(() => this.bpmnUi()?.xml);
  protected readonly bpmnError = computed(() => this.bpmnUi()?.error);

  protected readonly realtimeState = computed(() => this.detailState()?.realtime);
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
  protected readonly elementHistory = computed(() => this.detailState()?.elementHistory?.elements ?? []);
  // Failed jobs (dùng để feed ProblemsTab)
  protected readonly failedJobs = computed(() => this.jobsHistory().filter((j) => j.status === 'failed'));
  // Admin actions (nếu store có, không thì [])
  protected readonly adminActions = computed(() => (this.detailState() as any)?.adminActions ?? []);
  protected readonly realtimeConnected = computed(() => this.realtimeState()?.connected ?? false);

  /** XML dạng string để render trong <details> fallback. */
  protected readonly bpmnXmlAsString = computed<string>(() => {
    const raw = this.bpmnXml();
    if (!raw) return '';
    if (typeof raw === 'string') return raw;
    return '[Không thể hiển thị: định dạng không phải string]';
  });

  // ==========================================================================
  // 10. STORE SELECTORS — Element History / Inspector
  // ==========================================================================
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

  // ==========================================================================
  // 11. STORE SELECTORS — Summary polling
  // ==========================================================================
  protected readonly pollingUi = computed(() => this.detailState()?.summaryPolling);
  protected readonly isPolling = computed(() => !!this.pollingUi()?.polling);
  protected readonly lastSummary = computed(() => this.pollingUi()?.lastSummary);

  // ==========================================================================
  // 12. FORMS
  // ==========================================================================
  protected readonly terminateForm: FormGroup;
  protected readonly updateVarForm: FormGroup;
  protected readonly moveTokenForm: FormGroup;

  // ==========================================================================
  // 13. CONSTRUCTOR — init forms + register reactive effects
  // ==========================================================================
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
    // Update Variable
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
          { emitEvent: false },
        );
      }
    });

    // Move Token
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
          { emitEvent: false },
        );
      }
    });

    // Terminate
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

  /** Effect lắng nghe yêu cầu highlight element từ Timeline → chuyển sang tab Diagram. */
  private registerTimelineLinkEffect(): void {
    effect(
      () => {
        const key = this.linkToDiagram.consume();
        if (key != null) {
          this.setActiveTab('story');
          const el = this.detail()?.activeElements?.find((e: ActiveElement) => e.elementInstanceKey === key);
          if (el?.elementId) {
            this.store.dispatch(ProcessInstanceDetailActions.selectDiagramElement({ elementId: el.elementId }));
          }
        }
      },
      { allowSignalWrites: true },
    );
  }

  // ==========================================================================
  // 14. LIFECYCLE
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

    if (typeof document !== 'undefined') {
      document.addEventListener('visibilitychange', this.onVisibilityChange);
      document.addEventListener('fullscreenchange', this.onDocFullscreenChange);
    }
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();

    this.realtimeStore.disconnect();

    if (typeof document !== 'undefined') {
      document.removeEventListener('visibilitychange', this.onVisibilityChange);
      document.removeEventListener('fullscreenchange', this.onDocFullscreenChange);
    }

    this.store.dispatch(ProcessInstanceDetailActions.stopSummaryPolling());
    this.store.dispatch(ProcessInstanceDetailActions.reset());
  }

  // ==========================================================================
  // 15. GLOBAL DOCUMENT LISTENERS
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
   * Lắng nghe sự kiện fullscreen của browser để:
   *  - Cập nhật signal `isBpmnFullscreen` cho template.
   *  - Reset viewport BPMN khi vừa thoát fullscreen (kích thước container thay đổi).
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

  /** Nhấn ESC để thoát fullscreen (an toàn khi CDK Dialog không capture được). */
  @HostListener('document:keydown.escape')
  protected onEscapeFullscreen(): void {
    if (typeof document === 'undefined') return;
    if (this.isBpmnFullscreen() && document.fullscreenElement) {
      void document.exitFullscreen();
    }
  }

  // ==========================================================================
  // 16. FULLSCREEN — Diagram (bao gồm cả inspector)
  // ==========================================================================

  /**
   * Bật / tắt fullscreen cho vùng `.diagram-layout`.
   *
   * Lý do request fullscreen trên `.diagram-layout` (thay vì trên element BPMN):
   * Fullscreen API chỉ hiển thị subtree của element được request. Nếu chỉ
   * request trên `app-bpmn-viewer`, thì `app-element-inspector` (sibling nằm
   * ngoài subtree) sẽ bị ẩn → mất panel "Chi tiết node".
   */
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
  // 17. LOAD / RETRY
  // ==========================================================================
  protected onRetry(): void {
    this.store.dispatch(ProcessInstanceDetailActions.retryLoadDetail());
  }

  protected onRefresh(): void {
    this.store.dispatch(ProcessInstanceDetailActions.refreshDetail());
  }

  // ==========================================================================
  // 18. TAB NAVIGATION
  // ==========================================================================
  protected setActiveTab(tab: ProcessInstanceDetailTab): void {
    this.store.dispatch(ProcessInstanceDetailActions.setActiveTab({ tab }));
  }

  // ==========================================================================
  // 19. SUSPEND / RESUME  (US-014)
  // ==========================================================================
  protected onSuspend(): void {
    this.store.dispatch(ProcessInstanceDetailActions.suspend({ id: this.instanceId() }));
  }

  protected onResume(): void {
    this.store.dispatch(ProcessInstanceDetailActions.resume({ id: this.instanceId() }));
  }
  // ==== THÊM ==== — Hero callbacks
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
  // 20. TERMINATE  (US-015)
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
  // 21. UPDATE VARIABLE  (US-017)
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
  // 22. MOVE TOKEN  (US-018)
  // ==========================================================================
  protected openMoveTokenModal(fromElementInstanceKey: number, fromElementId: string, toElementId?: string): void {
    this.store.dispatch(
      ProcessInstanceDetailActions.openMoveTokenModal({
        fromElementInstanceKey,
        fromElementId,
        toElementId,
      }),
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
      }),
    );
  }

  // ==========================================================================
  // 23. DIAGRAM / BPMN / INSPECTOR  (US-019 MR)
  // ==========================================================================
  protected onSelectBpmnElement(elementId: string, elementName?: string): void {
    this.store.dispatch(ProcessInstanceDetailActions.selectBPMNElement({ elementId, elementName }));
  }

  protected onBpmnElementClick(elementId: string): void {
    this.store.dispatch(ProcessInstanceDetailActions.selectDiagramElement({ elementId }));
  }

  protected onCloseInspector(): void {
    this.store.dispatch(ProcessInstanceDetailActions.selectDiagramElement({ elementId: null }));
  }

  protected onViewInTimeline(): void {
    if (!this.selectedElementId()) return;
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
  // 24. JOBS FILTER  (tab Jobs)
  // ==========================================================================
  protected onJobsFilterChange(filter: 'active' | 'history'): void {
    this.jobsFilter.set(filter);
    if (filter === 'active') return;

    const id = this.instanceId();
    if (!id) return;

    this.jobsHistoryStatus.set('loading');
    this.jobService
      .list({
        processInstanceId: id,
        status: ['completed', 'failed', 'cancelled'],
        page: 1,
        pageSize: 100,
      })
      .subscribe({
        next: (res) => {
          this.jobsHistory.set(res.data ?? []);
          this.jobsHistoryStatus.set('succeeded');
        },
        error: () => {
          this.jobsHistoryStatus.set('failed');
        },
      });
  }

  // ==========================================================================
  // 25. GUARDS FOR ACTION BAR VISIBILITY  (BR-013)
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

  protected canMoveToken(): boolean {
    return this.canOverride();
  }

  // ==========================================================================
  // 26. HELPERS — display formatting
  // ==========================================================================
  protected statusVariant(status: string): 'success' | 'warning' | 'danger' | 'info' | 'neutral' {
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

  // Tương thích với định dạng snake_case lẫn camelCase.
  protected isElementActive(elementId: string): boolean {
    const d: any = this.detail();
    const activeElements = d?.active_elements || d?.activeElements;
    return !!activeElements?.some((el: any) => (el.element_id || el.elementId) === elementId);
  }

  /**
   * Nhóm biến theo scope element instance.
   * Biến không có scope (instance-level) gom vào group scopeKey = null.
   */
  protected groupVariablesByScope(): Array<{
    scopeKey: number | null;
    variables: VariableItem[];
  }> {
    const vars = this.detail()?.variables ?? [];
    const groups = new Map<number | null, VariableItem[]>();
    for (const v of vars) {
      const key = v.scopeElementInstanceKey ?? null;
      if (!groups.has(key)) groups.set(key, []);
      groups.get(key)!.push(v);
    }
    return Array.from(groups.entries()).map(([scopeKey, variables]) => ({
      scopeKey,
      variables,
    }));
  }

  // ==========================================================================
  // 27. VALIDATORS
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

  // Problems count cho badge
  protected readonly problemsCount = computed(() => {
    const d = this.detail();
    if (!d) return 0;
    const incidents = d.openIncidents?.length ?? 0;
    const realtimeInc = this.realtimeState()?.recentIncidents?.length ?? 0;
    const failed = this.failedJobs().length;
    const admin = this.adminActions().length;
    return incidents + realtimeInc + failed + admin;
  });

  // Chuyển sang story tab + scroll tới element
  protected onViewInStoryTab(): void {
    this.setActiveTab('story');
  }
}
