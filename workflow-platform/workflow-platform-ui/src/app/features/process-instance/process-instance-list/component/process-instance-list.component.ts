import {
  Component,
  OnInit,
  OnDestroy,
  signal,
  computed,
  inject,
  effect,
  ChangeDetectionStrategy,
  AfterViewInit,
  ElementRef,
  ViewChild,
  HostListener,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  FormsModule,
  FormBuilder,
  FormGroup,
  Validators,
  AbstractControl,
  ValidationErrors,
  ReactiveFormsModule,
} from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';

import { ProcessInstanceListActions, ProcessInstanceListFilter } from '../store/process-instance-list.action';
import { ProcessInstanceListState } from '../types/process-instance-list.state';
import { ProcessInstanceListItemResponse } from '../../models';
import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { toUtcIsoOrUndefined } from '../../../../core/utils/datetime.util';
import { ProcessInstanceStatusStore } from '../../process-instance-status.store';
import { RealtimeService } from '../../../../core/realtime/realtime.service';

type StatusFilter = 'running' | 'suspended' | 'completed' | 'terminated' | 'incident';
type DatePreset = 'today' | '7d' | '30d';
type KpiIcon = 'stack' | 'play' | 'pause' | 'alert' | 'check' | 'clock';
type KpiVariant = 'neutral' | 'success' | 'warning' | 'danger' | 'info';

interface KpiCard {
  readonly key: string;
  readonly label: string;
  readonly value: number | null;
  readonly variant: KpiVariant;
  readonly icon: KpiIcon;
  readonly hint: string | null;
}

@Component({
  selector: 'app-process-instance-list',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule, RouterLink, DateRelativePipe],
  templateUrl: './process-instance-list.component.html',
  styleUrl: './process-instance-list.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProcessInstanceListComponent implements OnInit, OnDestroy, AfterViewInit {
  // ==========================================================================
  // Static / Injected
  // ==========================================================================
  protected readonly Math = Math;

  private readonly store = inject(Store<{ processInstanceList: ProcessInstanceListState }>);
  private readonly fb = inject(FormBuilder);
  private readonly instanceStatusStore = inject(ProcessInstanceStatusStore);
  private readonly realtime = inject(RealtimeService);

  @ViewChild('tableWrapper') private tableWrapper?: ElementRef<HTMLElement>;

  // ==========================================================================
  // Scroll state (for "new items" banner)
  // ==========================================================================
  private readonly scrollTop = signal(0);
  protected readonly isScrolled = computed(() => this.scrollTop() > 80);
  private readonly listState = this.store.selectSignal((s) => s.processInstanceList);
  private readonly refreshedForInstanceIds = new Set<string>();

  readonly panelFilterCount = computed(
    () =>
      (this.startedByServiceIdFilter() ? 1 : 0) +
      (this.startedAfterFilter() ? 1 : 0) +
      (this.startedBeforeFilter() ? 1 : 0) +
      (this.hasIncidentFilter() ? 1 : 0),
  );

  // ==========================================================================
  // View selectors — items merge HTTP + patches + inserts
  // ==========================================================================
  private readonly patchRowCache = new WeakMap<
    ProcessInstanceListItemResponse,
    {
      status: string | undefined;
      openIncidentCount: number | undefined;
      endTime: string | undefined;
      merged: ProcessInstanceListItemResponse;
    }
  >();

  protected readonly items = computed<ProcessInstanceListItemResponse[]>(() => {
    const httpItems: ProcessInstanceListItemResponse[] = this.listState()?.list?.items ?? [];
    const patches = this.instanceStatusStore.patches();
    const inserts = this.instanceStatusStore.inserts();

    // 1) Merge HTTP items + patches
    const merged: ProcessInstanceListItemResponse[] = httpItems.map((item) => {
      const patch = item.id ? patches.get(item.id) : null;
      if (!patch) return item;

      const mergedStatus = patch.status ?? item.status;
      const mergedIncident = patch.openIncidentCount !== undefined ? patch.openIncidentCount : item.openIncidentCount;
      const mergedEndTime = patch.endTime !== undefined ? (patch.endTime ?? undefined) : item.endTime;

      const cached = this.patchRowCache.get(item);
      if (
        cached &&
        cached.status === mergedStatus &&
        cached.openIncidentCount === mergedIncident &&
        cached.endTime === mergedEndTime
      ) {
        return cached.merged;
      }

      const mergedItem = {
        ...item,
        status: mergedStatus,
        openIncidentCount: mergedIncident,
        endTime: mergedEndTime,
      };
      this.patchRowCache.set(item, {
        status: mergedStatus,
        openIncidentCount: mergedIncident,
        endTime: mergedEndTime,
        merged: mergedItem,
      });
      return mergedItem;
    });

    // 2) Chỉ giữ inserts CHƯA có trong HTTP list
    const httpIds = new Set(merged.map((i: ProcessInstanceListItemResponse) => i.id).filter(Boolean) as string[]);
    const freshInserts = inserts.filter((i: ProcessInstanceListItemResponse) => i.id && !httpIds.has(i.id));

    // 3) Sort guard
    const canInsertAtTop = this.sortBy() === 'startTime' && this.sortDir() === 'desc';

    return canInsertAtTop ? [...freshInserts, ...merged] : merged;
  });

  private readonly insertedIds = computed<Set<string>>(() => {
    const ids = this.instanceStatusStore
      .inserts()
      .map((i: ProcessInstanceListItemResponse) => i.id)
      .filter((id): id is string => !!id);
    return new Set(ids);
  });

  protected isNewlyInserted(id?: string): boolean {
    return !!id && this.insertedIds().has(id);
  }

  protected readonly pendingInserts = computed<ProcessInstanceListItemResponse[]>(() => {
    const httpItems: ProcessInstanceListItemResponse[] = this.listState()?.list?.items ?? [];
    const httpIds = new Set(httpItems.map((i: ProcessInstanceListItemResponse) => i.id).filter(Boolean) as string[]);

    return this.instanceStatusStore
      .inserts()
      .filter((i: ProcessInstanceListItemResponse) => i.id && !httpIds.has(i.id));
  });

  protected readonly pendingCount = computed(() => this.pendingInserts().length);

  /** Signal realtime connection — dùng cho indicator trên UI. */
  protected readonly realtimeConnected = this.realtime.connected;

  protected readonly listStatus = computed(() => this.listState()?.list?.status || 'idle');
  protected readonly listError = computed(() => this.listState()?.list?.error);
  protected readonly pagination = computed(() => this.listState()?.list?.pagination || null);

  protected readonly controls = computed(() => this.listState()?.controls);
  protected readonly currentPage = computed(() => this.controls()?.currentPage ?? 1);
  protected readonly pageSize = computed(() => this.controls()?.pageSize ?? 20);
  protected readonly sortBy = computed(() => this.controls()?.sortBy ?? 'startTime');
  protected readonly sortDir = computed(() => this.controls()?.sortDir ?? 'desc');

  // Lookup
  protected readonly processDefinitions = computed(() => this.listState()?.lookup?.processDefinitions ?? []);
  protected readonly services = computed(() => this.listState()?.lookup?.services ?? []);

  // Start Instance modal
  protected readonly startUi = computed(() => this.listState()?.startInstance);
  protected readonly showStartModal = computed(() => !!this.startUi()?.modalOpen);
  protected readonly startActionStatus = computed(() => this.startUi()?.actionStatus ?? 'idle');
  protected readonly startActionError = computed(() => this.startUi()?.actionError);

  // Bulk Terminate modal
  protected readonly bulkUi = computed(() => this.listState()?.bulkTerminate);
  protected readonly showBulkTerminateModal = computed(() => !!this.bulkUi()?.modalOpen);
  protected readonly bulkPreviewStatus = computed(() => this.bulkUi()?.previewStatus ?? 'idle');
  protected readonly bulkMatchedCount = computed(() => this.bulkUi()?.previewMatchedCount);
  protected readonly bulkActionStatus = computed(() => this.bulkUi()?.actionStatus ?? 'idle');
  protected readonly bulkActionError = computed(() => this.bulkUi()?.actionError);
  protected readonly bulkSyncResult = computed(() => this.bulkUi()?.syncResult);

  // Bulk Tracking modal
  protected readonly trackingUi = computed(() => this.listState()?.bulkTracking);
  protected readonly showTrackingModal = computed(() => !!this.trackingUi()?.modalOpen);

  // Export CSV
  protected readonly exportStatus = computed(() => this.listState()?.exportCsv?.status ?? 'idle');

  // ==========================================================================
  // KPI cards — derived best-effort từ pagination + filter
  //
  // NOTE: Hiện tại backend chưa trả về tổng hợp theo status trong 1 call.
  // Ta chỉ có `totalItems` của filter hiện tại. Khi user không chọn status cụ thể
  // (hoặc chọn duy nhất 1 status), ta mới hiển thị con số. Ngược lại hiển thị "—".
  //
  // TODO: Khi có backend aggregate:
  //   GET /api/v1/process-instances/kpi?environmentId=...
  //   → { running, suspended, incidents, completed, avgRuntimeMs }
  //   thì thay bằng signal riêng, không phụ thuộc filter.
  // ==========================================================================
  protected readonly kpiCards = computed<KpiCard[]>(() => {
    const p = this.pagination();
    const total = p?.totalItems ?? null;
    const statusF = this.statusFilter();
    const hasInc = this.hasIncidentFilter();

    const single = (s: StatusFilter) => statusF.length === 1 && statusF[0] === s;
    const onlyIncident = hasInc && statusF.length === 0;

    return [
      {
        key: 'total',
        label: 'Tổng cộng',
        value: total,
        variant: 'neutral',
        icon: 'stack',
        hint: 'instances trong bộ lọc',
      },
      {
        key: 'running',
        label: 'Đang chạy',
        value: single('running') ? total : null,
        variant: 'success',
        icon: 'play',
        hint: null,
      },
      {
        key: 'suspended',
        label: 'Tạm dừng',
        value: single('suspended') ? total : null,
        variant: 'warning',
        icon: 'pause',
        hint: null,
      },
      {
        key: 'incident',
        label: 'Sự cố',
        value: single('incident') || onlyIncident ? total : null,
        variant: 'danger',
        icon: 'alert',
        hint: null,
      },
      {
        key: 'completed',
        label: 'Hoàn tất',
        value: single('completed') ? total : null,
        variant: 'info',
        icon: 'check',
        hint: null,
      },
    ];
  });

  // ==========================================================================
  // Row selection (multi-select)
  // ==========================================================================
  protected readonly selectedIds = signal<Set<string>>(new Set());

  protected readonly selectedCount = computed(() => this.selectedIds().size);

  protected readonly allRowsSelected = computed(() => {
    const ids = this.items()
      .map((i) => i.id)
      .filter((id): id is string => !!id);
    if (ids.length === 0) return false;
    const selected = this.selectedIds();
    return ids.every((id) => selected.has(id));
  });

  protected isRowSelected(id?: string): boolean {
    return !!id && this.selectedIds().has(id);
  }

  protected toggleRowSelection(id?: string): void {
    if (!id) return;
    this.selectedIds.update((set) => {
      const next = new Set(set);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  protected toggleAllRows(): void {
    const ids = this.items()
      .map((i) => i.id)
      .filter((id): id is string => !!id);
    const selected = this.selectedIds();
    const allSelected = ids.length > 0 && ids.every((id) => selected.has(id));

    this.selectedIds.set(allSelected ? new Set() : new Set(ids));
  }

  protected clearSelection(): void {
    this.selectedIds.set(new Set());
  }

  // ==========================================================================
  // Row action menu (3-dot)
  // ==========================================================================
  protected readonly openMenuId = signal<string | null>(null);
  protected readonly menuPosition = signal<{ top: number; right: number } | null>(null);

  protected toggleActionMenu(id: string, event: MouseEvent): void {
    event.stopPropagation();
    if (this.openMenuId() === id) {
      this.openMenuId.set(null);
      this.menuPosition.set(null);
      return;
    }

    const btn = event.currentTarget as HTMLElement;
    const rect = btn.getBoundingClientRect();

    // Tính toán vị trí fixed dựa trên viewport
    this.menuPosition.set({
      top: rect.bottom + 4,
      right: window.innerWidth - rect.right,
    });
    this.openMenuId.set(id);
  }

  @HostListener('document:click')
  protected closeActionMenu(): void {
    if (this.openMenuId()) {
      this.openMenuId.set(null);
      this.menuPosition.set(null);
    }
  }

  @HostListener('window:scroll')
  protected onWindowScroll(): void {
    // Đóng menu khi cuộn trang để tránh menu bị trôi lơ lửng
    if (this.openMenuId()) {
      this.openMenuId.set(null);
      this.menuPosition.set(null);
    }
  }

  // ==========================================================================
  // Copy to clipboard (Business Key, Instance ID)
  // ==========================================================================
  protected async copyToClipboard(text: string, event: Event): Promise<void> {
    event.stopPropagation();
    try {
      await navigator.clipboard.writeText(text);
    } catch {
      // Fallback: execCommand (Safari < 13.1 / context không secure)
      const ta = document.createElement('textarea');
      ta.value = text;
      ta.style.position = 'fixed';
      ta.style.opacity = '0';
      document.body.appendChild(ta);
      ta.select();
      try {
        document.execCommand('copy');
      } finally {
        document.body.removeChild(ta);
      }
    }
    this.openMenuId.set(null);
  }

  // ==========================================================================
  // Date range presets
  // ==========================================================================
  protected readonly datePreset = signal<DatePreset | null>(null);

  protected isPresetActive(p: DatePreset): boolean {
    return this.datePreset() === p;
  }

  protected applyDatePreset(p: DatePreset): void {
    const now = new Date();
    const from = new Date(now);

    if (p === 'today') {
      from.setHours(0, 0, 0, 0);
    } else if (p === '7d') {
      from.setDate(from.getDate() - 7);
    } else {
      from.setDate(from.getDate() - 30);
    }

    this.startedAfterFilter.set(this.toLocalDatetimeLocal(from));
    this.startedBeforeFilter.set(this.toLocalDatetimeLocal(now));
    this.datePreset.set(p);
    this.applyFilter();
  }

  /** Chuyển Date → `yyyy-MM-ddTHH:mm` mà input[type=datetime-local] yêu cầu. */
  private toLocalDatetimeLocal(d: Date): string {
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(
      d.getHours(),
    )}:${pad(d.getMinutes())}`;
  }

  // ==========================================================================
  // Local filter form (US-012)
  // ==========================================================================
  protected readonly statusFilter = signal<StatusFilter[]>(['running']);
  protected readonly processKeyFilter = signal<string>('');
  protected readonly businessKeyFilter = signal<string>('');
  protected readonly startedByServiceIdFilter = signal<string>('');
  protected readonly startedAfterFilter = signal<string>('');
  protected readonly startedBeforeFilter = signal<string>('');
  protected readonly hasIncidentFilter = signal<boolean>(false);

  // ==========================================================================
  // Forms
  // ==========================================================================
  protected readonly startForm: FormGroup;
  protected readonly bulkTerminateForm: FormGroup;

  // Options cho status multi-select
  protected readonly STATUS_OPTIONS: { value: StatusFilter; label: string }[] = [
    { value: 'running', label: 'Đang chạy' },
    { value: 'suspended', label: 'Tạm dừng' },
    { value: 'completed', label: 'Hoàn tất' },
    { value: 'terminated', label: 'Đã hủy' },
    { value: 'incident', label: 'Sự cố' },
  ];

  protected readonly PAGE_SIZE_OPTIONS = [10, 20, 50, 100];

  constructor() {
    this.startForm = this.fb.group({
      processKey: ['', Validators.required],
      businessKey: [''],
      variablesJson: ['{}', [this.jsonValidator, this.maxSizeValidator(1024 * 1024)]],
    });

    this.bulkTerminateForm = this.fb.group({
      reason: ['', [Validators.required, Validators.minLength(10)]],
      confirm: [false, Validators.requiredTrue],
      confirmedCount: ['', Validators.required],
    });

    // Khi có WS event cho instance chưa từng thấy → fetch 1 lần và prepend row
    effect(
      () => {
        const evt = this.instanceStatusStore.lastEvent();
        if (!evt) return;

        const httpItems: ProcessInstanceListItemResponse[] = this.listState()?.list?.items ?? [];
        const httpIds = new Set(
          httpItems.map((i: ProcessInstanceListItemResponse) => i.id).filter(Boolean) as string[],
        );

        const insertedIds = new Set(
          this.instanceStatusStore
            .inserts()
            .map((i: ProcessInstanceListItemResponse) => i.id)
            .filter((id): id is string => !!id),
        );

        if (httpIds.has(evt.instanceId) || insertedIds.has(evt.instanceId)) return;
        if (this.refreshedForInstanceIds.has(evt.instanceId)) return;

        this.refreshedForInstanceIds.add(evt.instanceId);
        this.instanceStatusStore.ensureInserted(evt.instanceId);
      },
      { allowSignalWrites: true },
    );
  }

  ngAfterViewInit(): void {
    const el = this.tableWrapper?.nativeElement;
    if (!el) return;

    el.addEventListener('scroll', (e) => this.scrollTop.set((e.target as HTMLElement).scrollTop), { passive: true });
  }

  /** User bấm banner "N instance mới" → clear inserts + refresh HTTP 1 lần. */
  protected onDismissBanner(): void {
    this.instanceStatusStore.clearInserts();
    this.refreshedForInstanceIds.clear();
    this.scrollTop.set(0);
    this.tableWrapper?.nativeElement.scrollTo({ top: 0, behavior: 'smooth' });
    this.store.dispatch(ProcessInstanceListActions.refreshList());
  }

  // ==========================================================================
  // Lifecycle
  // ==========================================================================
  ngOnInit(): void {
    this.applyFilter();
    this.store.dispatch(ProcessInstanceListActions.loadActiveProcessDefinitions());
    this.store.dispatch(ProcessInstanceListActions.loadActiveServices());
  }

  ngOnDestroy(): void {
    this.store.dispatch(ProcessInstanceListActions.reset());
  }

  // ==========================================================================
  // Filter & pagination
  // ==========================================================================
  private buildFilter(overrides: Partial<ProcessInstanceListFilter> = {}): ProcessInstanceListFilter {
    return {
      page: 1,
      pageSize: this.pageSize(),
      status: this.statusFilter().length > 0 ? this.statusFilter() : undefined,
      processKey: this.processKeyFilter() || undefined,
      businessKey: this.businessKeyFilter() || undefined,
      startedByServiceId: this.startedByServiceIdFilter() || undefined,
      startedAfter: toUtcIsoOrUndefined(this.startedAfterFilter()),
      startedBefore: toUtcIsoOrUndefined(this.startedBeforeFilter()),
      hasIncident: this.hasIncidentFilter() || undefined,
      sortBy: this.sortBy(),
      sortDir: this.sortDir(),
      ...overrides,
    };
  }

  protected applyFilter(): void {
    this.instanceStatusStore.clearInserts();
    this.refreshedForInstanceIds.clear();
    this.clearSelection();
    this.store.dispatch(ProcessInstanceListActions.applyFilter({ filter: this.buildFilter() }));
  }

  protected resetFilter(): void {
    this.statusFilter.set(['running']);
    this.processKeyFilter.set('');
    this.businessKeyFilter.set('');
    this.startedByServiceIdFilter.set('');
    this.startedAfterFilter.set('');
    this.startedBeforeFilter.set('');
    this.hasIncidentFilter.set(false);
    this.datePreset.set(null);

    this.instanceStatusStore.clearInserts();
    this.refreshedForInstanceIds.clear();
    this.clearSelection();

    this.store.dispatch(ProcessInstanceListActions.resetFilter());
  }

  protected onRefresh(): void {
    this.store.dispatch(ProcessInstanceListActions.refreshList());
  }

  protected onPageChange(page: number): void {
    this.clearSelection();
    this.store.dispatch(ProcessInstanceListActions.changePage({ page }));
  }

  protected onPageSizeChange(pageSize: number): void {
    this.clearSelection();
    this.store.dispatch(ProcessInstanceListActions.changePageSize({ pageSize }));
  }

  protected onSort(column: string): void {
    const currentBy = this.sortBy();
    const currentDir = this.sortDir();
    const nextDir: 'asc' | 'desc' = currentBy === column && currentDir === 'desc' ? 'asc' : 'desc';
    this.store.dispatch(ProcessInstanceListActions.changeSort({ sortBy: column, sortDir: nextDir }));
  }

  protected toggleStatus(value: StatusFilter): void {
    const current = this.statusFilter();
    if (current.includes(value)) {
      this.statusFilter.set(current.filter((v) => v !== value));
    } else {
      this.statusFilter.set([...current, value]);
    }
  }

  protected isStatusChecked(value: StatusFilter): boolean {
    return this.statusFilter().includes(value);
  }

  // ==========================================================================
  // Start Instance modal
  // ==========================================================================
  protected openStartModal(): void {
    this.startForm.reset({ processKey: '', businessKey: '', variablesJson: '{}' });
    this.store.dispatch(ProcessInstanceListActions.openStartModal());
  }

  protected closeStartModal(): void {
    this.store.dispatch(ProcessInstanceListActions.closeStartModal());
  }

  protected onStartInstance(): void {
    if (this.startForm.invalid) return;

    const v = this.startForm.value;
    let variables: Record<string, any> = {};
    try {
      variables = v.variablesJson ? JSON.parse(v.variablesJson) : {};
    } catch {
      return;
    }

    this.store.dispatch(
      ProcessInstanceListActions.startInstance({
        request: {
          processKey: v.processKey,
          businessKey: v.businessKey || undefined,
          variables,
        },
      }),
    );
  }

  protected variablesSizeBytes(): number {
    const v = this.startForm.get('variablesJson')?.value ?? '';
    return new Blob([v]).size;
  }

  // ==========================================================================
  // Bulk Terminate modal
  // ==========================================================================
  protected openBulkTerminateModal(): void {
    this.bulkTerminateForm.reset({ reason: '', confirm: false, confirmedCount: '' });
    this.store.dispatch(ProcessInstanceListActions.openBulkTerminateModal());
    // Preview matched count ngay khi mở
    this.store.dispatch(
      ProcessInstanceListActions.previewBulkTerminateMatchCount({
        filter: this.buildFilter(),
      }),
    );
  }

  protected closeBulkTerminateModal(): void {
    this.store.dispatch(ProcessInstanceListActions.closeBulkTerminateModal());
  }

  protected bulkConfirmedCountMismatch(): boolean {
    const typed = Number(this.bulkTerminateForm.get('confirmedCount')?.value);
    const matched = this.bulkMatchedCount();
    if (matched == null) return true;
    return isNaN(typed) || typed !== matched;
  }

  protected onBulkTerminate(): void {
    if (this.bulkTerminateForm.invalid) return;
    if (this.bulkConfirmedCountMismatch()) return;

    const v = this.bulkTerminateForm.value;
    const matched = this.bulkMatchedCount() ?? 0;

    this.store.dispatch(
      ProcessInstanceListActions.bulkTerminate({
        filter: this.buildFilter(),
        reason: v.reason,
        confirm: true,
        matchedCount: matched,
      }),
    );
  }

  // ==========================================================================
  // Bulk Tracking modal
  // ==========================================================================
  protected closeTrackingModal(): void {
    this.store.dispatch(ProcessInstanceListActions.closeBulkTrackingModal());
  }

  protected onDownloadBulkLog(): void {
    const id = this.trackingUi()?.backgroundJobId;
    if (!id) return;
    this.store.dispatch(ProcessInstanceListActions.downloadBulkJobLog({ backgroundJobId: id }));
  }

  // ==========================================================================
  // Export CSV
  // ==========================================================================
  protected onExportCSV(): void {
    this.store.dispatch(ProcessInstanceListActions.exportListCSV({ filter: this.buildFilter() }));
  }

  // ==========================================================================
  // Helpers — status / tracking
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
        return 'Đang chạy';
      case 'suspended':
        return 'Tạm dừng';
      case 'completed':
        return 'Hoàn tất';
      case 'terminated':
        return 'Đã hủy';
      case 'incident':
        return 'Sự cố';
      default:
        return status;
    }
  }

  protected trackingProgress(): number {
    return this.trackingUi()?.progress ?? 0;
  }

  protected trackingJobEnded(): boolean {
    const s = this.trackingUi()?.jobStatus;
    return s === 'completed' || s === 'failed';
  }

  // ==========================================================================
  // Validators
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

  private maxSizeValidator(maxBytes: number) {
    return (control: AbstractControl): ValidationErrors | null => {
      const v = control.value ?? '';
      const size = new Blob([v]).size;
      return size > maxBytes ? { maxSize: { actual: size, max: maxBytes } } : null;
    };
  }
}
