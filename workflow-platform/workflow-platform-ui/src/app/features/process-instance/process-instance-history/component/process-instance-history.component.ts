import {
  Component,
  OnInit,
  OnDestroy,
  signal,
  computed,
  inject,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';

import {
  ProcessInstanceHistoryActions,
  ProcessInstanceHistoryFilter,
  ProcessInstanceHistorySection,
} from '../store/process-instance-history.action';
import { ProcessInstanceHistoryState } from '../types/process-instance-history.state';
import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';

@Component({
  selector: 'app-process-instance-history',
  standalone: true,
  imports: [CommonModule, RouterLink, DateRelativePipe],
  templateUrl: './process-instance-history.component.html',
  styleUrl: './process-instance-history.component.scss',
})
export class ProcessInstanceHistoryComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly store = inject(
    Store<{ processInstanceHistory: ProcessInstanceHistoryState }>
  );
  protected readonly Math = Math;
  private readonly historyState = this.store.selectSignal(
    (s) => s.processInstanceHistory
  );

  // ==========================================================================
  // View selectors — metadata
  // ==========================================================================
  protected readonly metaStatus = computed(
    () => this.historyState()?.meta?.status || 'idle'
  );
  protected readonly metaError = computed(
    () => this.historyState()?.meta?.error
  );
  protected readonly instanceMeta = computed(
    () => this.historyState()?.meta?.data
  );

  // Filter chip
  protected readonly activeFilter = computed(
    () => this.historyState()?.activeFilter || 'all'
  );

  // ==========================================================================
  // View selectors — 4 section
  // ==========================================================================
  protected readonly elementsSection = computed(
    () => this.historyState()?.elements
  );
  protected readonly variablesSection = computed(
    () => this.historyState()?.variables
  );
  protected readonly incidentsSection = computed(
    () => this.historyState()?.incidents
  );
  protected readonly adminActionsSection = computed(
    () => this.historyState()?.adminActions
  );

  // Token moves (merge vào adminActions)
  protected readonly tokenMovesSection = computed(
    () => this.historyState()?.tokenMoves
  );

  // Merged view: adminActions items + tokenMoves items (US-016/S4)
  protected readonly mergedAdminActions = computed(() => {
    const admin = this.adminActionsSection()?.items ?? [];
    const moves = this.tokenMovesSection()?.items ?? [];

    // Chuyển token moves → shape của AdminActionItem để hiển thị đồng nhất
    const movesAsAdmin = moves.map((m: any) => ({
      action: 'instance.token_move',
      description:
        (m.fromElementName || m.fromElementId) +
        ' → ' +
        (m.toElementName || m.toElementId),
      performedBy: m.movedByName,
      performedAt: m.movedAt,
      reason: m.moveReason,
    }));

    // Sort descending theo performedAt
    return [...admin, ...movesAsAdmin].sort((a: any, b: any) => {
      const ta = a?.performedAt ? new Date(a.performedAt).getTime() : 0;
      const tb = b?.performedAt ? new Date(b.performedAt).getTime() : 0;
      return tb - ta;
    });
  });

  // Counts hiển thị trên filter chip
  protected readonly counts = computed(() => ({
    elements: this.elementsSection()?.pagination?.totalItems ?? 0,
    variables: this.variablesSection()?.pagination?.totalItems ?? 0,
    incidents: this.incidentsSection()?.pagination?.totalItems ?? 0,
    admin:
      (this.adminActionsSection()?.pagination?.totalItems ?? 0) +
      (this.tokenMovesSection()?.items?.length ?? 0),
  }));

  // ==========================================================================
  // Local state
  // ==========================================================================
  protected readonly instanceId = signal<string>('');

  protected readonly DEFAULT_PAGE_SIZE = 20;

  // Filter chip options
  protected readonly FILTER_OPTIONS: {
    value: ProcessInstanceHistoryFilter;
    label: string;
  }[] = [
      { value: 'all', label: 'Tất cả' },
      { value: 'elements', label: 'Elements' },
      { value: 'variables', label: 'Variables' },
      { value: 'incidents', label: 'Incidents' },
      { value: 'admin', label: 'Admin Actions' },
    ];

  // ==========================================================================
  // Lifecycle
  // ==========================================================================
  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id') || '';
    this.instanceId.set(id);

    // Load metadata tổng
    this.store.dispatch(ProcessInstanceHistoryActions.loadHistory({ id }));

    // Load từng section trang 1 song song
    this.store.dispatch(
      ProcessInstanceHistoryActions.loadElementHistory({
        id,
        page: 1,
        pageSize: this.DEFAULT_PAGE_SIZE,
      })
    );
    this.store.dispatch(
      ProcessInstanceHistoryActions.loadVariableHistory({
        id,
        page: 1,
        pageSize: this.DEFAULT_PAGE_SIZE,
      })
    );
    this.store.dispatch(
      ProcessInstanceHistoryActions.loadIncidentHistory({
        id,
        page: 1,
        pageSize: this.DEFAULT_PAGE_SIZE,
      })
    );
    this.store.dispatch(
      ProcessInstanceHistoryActions.loadAdminActions({
        id,
        page: 1,
        pageSize: this.DEFAULT_PAGE_SIZE,
      })
    );

    // US-016/S4: token moves không phân trang, load 1 lần
    this.store.dispatch(
      ProcessInstanceHistoryActions.loadTokenMoves({ id })
    );
  }

  ngOnDestroy(): void {
    this.store.dispatch(ProcessInstanceHistoryActions.reset());
  }

  // ==========================================================================
  // UI navigation
  // ==========================================================================
  protected setFilter(filter: ProcessInstanceHistoryFilter): void {
    this.store.dispatch(
      ProcessInstanceHistoryActions.setActiveFilter({ filter })
    );
  }

  protected showSection(section: ProcessInstanceHistoryFilter): boolean {
    return this.activeFilter() === 'all' || this.activeFilter() === section;
  }

  // ==========================================================================
  // Pagination per section
  // ==========================================================================
  protected onChangeSectionPage(
    section: ProcessInstanceHistorySection,
    page: number
  ): void {
    this.store.dispatch(
      ProcessInstanceHistoryActions.changeSectionPage({ section, page })
    );
  }

  protected onLoadMoreSection(section: ProcessInstanceHistorySection): void {
    this.store.dispatch(
      ProcessInstanceHistoryActions.loadMoreSection({ section })
    );
  }

  protected sectionPageInfo(section: ProcessInstanceHistorySection) {
    switch (section) {
      case 'elements':
        return this.elementsSection()?.pagination;
      case 'variables':
        return this.variablesSection()?.pagination;
      case 'incidents':
        return this.incidentsSection()?.pagination;
      case 'admin':
        return this.adminActionsSection()?.pagination;
    }
  }

  protected sectionStatus(section: ProcessInstanceHistorySection) {
    switch (section) {
      case 'elements':
        return this.elementsSection()?.status;
      case 'variables':
        return this.variablesSection()?.status;
      case 'incidents':
        return this.incidentsSection()?.status;
      case 'admin':
        return this.adminActionsSection()?.status;
    }
  }

  protected sectionError(section: ProcessInstanceHistorySection) {
    switch (section) {
      case 'elements':
        return this.elementsSection()?.error;
      case 'variables':
        return this.variablesSection()?.error;
      case 'incidents':
        return this.incidentsSection()?.error;
      case 'admin':
        return this.adminActionsSection()?.error;
    }
  }

  protected retrySection(section: ProcessInstanceHistorySection): void {
    const id = this.instanceId();
    const page = 1;
    const pageSize = this.DEFAULT_PAGE_SIZE;

    switch (section) {
      case 'elements':
        this.store.dispatch(
          ProcessInstanceHistoryActions.loadElementHistory({ id, page, pageSize })
        );
        break;
      case 'variables':
        this.store.dispatch(
          ProcessInstanceHistoryActions.loadVariableHistory({ id, page, pageSize })
        );
        break;
      case 'incidents':
        this.store.dispatch(
          ProcessInstanceHistoryActions.loadIncidentHistory({ id, page, pageSize })
        );
        break;
      case 'admin':
        this.store.dispatch(
          ProcessInstanceHistoryActions.loadAdminActions({ id, page, pageSize })
        );
        this.store.dispatch(
          ProcessInstanceHistoryActions.loadTokenMoves({ id })
        );
        break;
    }
  }

  // ==========================================================================
  // Helpers
  // ==========================================================================
  protected statusVariant(
    status: string
  ): 'success' | 'warning' | 'danger' | 'info' | 'neutral' {
    switch (status) {
      case 'completed':
        return 'success';
      case 'terminated':
        return 'danger';
      case 'active':
        return 'info';
      case 'open':
        return 'danger';
      case 'resolved':
        return 'success';
      case 'suspended':
        return 'warning';
      case 'running':
        return 'success';
      default:
        return 'neutral';
    }
  }

  protected formatValue(value: any): string {
    if (value === null || value === undefined) return '—';
    if (typeof value === 'object') return JSON.stringify(value);
    return String(value);
  }

  protected instanceStatusLabel(status: string): string {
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
}