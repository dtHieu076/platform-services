import { selectIncidentListState } from '../store/incident-list.reducer';

﻿import { Component, OnInit, OnDestroy, signal, computed, inject, effect } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { firstValueFrom, interval, Subscription } from 'rxjs';
import { IncidentListActions } from '../store/incident-list.action';
import { ConfirmDialogService } from '../../../../share/ui/confirm-dialog/confirm-dialog.service';
import { IncidentListItemResponse } from '../../models/incident.models';
@Component({
  selector: 'app-incident-list',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule, RouterLink],
  templateUrl: './incident-list.component.html',
  styleUrl: './incident-list.component.scss'
})
export class IncidentListComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store);
  private readonly fb = inject(FormBuilder);
  private readonly confirm = inject(ConfirmDialogService);

  private readonly state = this.store.selectSignal(selectIncidentListState);

  protected readonly items = computed<IncidentListItemResponse[]>(() => this.state()?.items || []);
  protected readonly status = computed(() => this.state()?.status || 'idle');
  protected readonly pagination = computed(() => this.state()?.pagination || null);
  protected readonly filter = computed(() => this.state()?.filter || {});
  protected readonly rowActionStatus = computed(() => this.state()?.rowActionStatus || {});
  protected readonly selectedIds = computed<string[]>(() => this.state()?.selectedIds || []);
  protected readonly bulkActionStatus = computed(() => this.state()?.bulkActionStatus || 'idle');
  protected readonly bulkActionResult = computed(() => this.state()?.bulkActionResult || null);
  protected readonly bulkActionJobId = computed<string | null>(() => this.state()?.bulkActionJobId || null);
  protected readonly bulkActionJob = computed(() => this.state()?.bulkActionJob || null);

  protected searchTerm = signal('');
  protected statusFilter = signal<string>('open');
  protected typeFilter = signal<string>('');
  protected showResolveModal = signal(false);
  protected showBulkRetryModal = signal(false);
  protected activeIncidentId = signal<string | null>(null);

  protected readonly resolveForm: FormGroup;
  protected readonly bulkForm: FormGroup;

  private pollingSub?: Subscription;

  constructor() {
    this.resolveForm = this.fb.group({ resolutionNote: ['', Validators.required] });
    this.bulkForm = this.fb.group({ note: [''] });

    // Auto poll background job cho bulk retry async
    effect(() => {
      const jobId = this.bulkActionJobId();
      this.stopPolling();
      if (jobId) {
        this.pollingSub = interval(3000).subscribe(() => {
          this.store.dispatch(IncidentListActions.pollBackgroundJob({ jobId }));
        });
      }
    });
  }

  ngOnInit(): void { this.load(); }

  ngOnDestroy(): void {
    this.stopPolling();
    this.store.dispatch(IncidentListActions.reset());
  }

  private stopPolling(): void {
    this.pollingSub?.unsubscribe();
    this.pollingSub = undefined;
  }

  protected load(): void {
    this.store.dispatch(IncidentListActions.loadList({
      filter: {
        page: this.filter().page ?? 1,
        pageSize: this.filter().pageSize ?? 20,
        status: this.statusFilter() || 'open',
        incidentType: this.typeFilter() || undefined,
        sortBy: 'createdAt',
        sortDir: 'desc'
      }
    }));
  }

  protected onSearch(): void { this.load(); }

  protected onStatusChange(value: string): void {
    this.statusFilter.set(value);
    this.store.dispatch(IncidentListActions.setFilter({ filter: { status: value, page: 1 } }));
    this.load();
  }

  protected onTypeChange(value: string): void {
    this.typeFilter.set(value);
    this.store.dispatch(IncidentListActions.setFilter({ filter: { incidentType: value || undefined, page: 1 } }));
    this.load();
  }

  protected onPageChange(page: number): void {
    this.store.dispatch(IncidentListActions.setPage({ page }));
    this.load();
  }

  protected onRefresh(): void {
    this.store.dispatch(IncidentListActions.refresh());
  }

  protected async onQuickRetry(id: string): Promise<void> {
    const ok = await firstValueFrom(this.confirm.confirm({
      title: 'Thử lại incident?',
      message: 'Hệ thống sẽ yêu cầu engine thử lại task bị lỗi.',
      confirmLabel: 'Thử lại'
    }));
    if (!ok) return;
    this.store.dispatch(IncidentListActions.quickRetry({ id }));
  }

  protected openResolveModal(id: string): void {
    this.activeIncidentId.set(id);
    this.resolveForm.reset();
    this.showResolveModal.set(true);
  }

  protected closeResolveModal(): void {
    this.showResolveModal.set(false);
    this.activeIncidentId.set(null);
  }

  protected onSubmitResolve(): void {
    const id = this.activeIncidentId();
    if (!id || this.resolveForm.invalid) return;
    this.store.dispatch(IncidentListActions.quickResolve({
      id,
      resolutionNote: this.resolveForm.value.resolutionNote
    }));
    this.closeResolveModal();
  }

  protected onToggleRow(id: string): void {
    this.store.dispatch(IncidentListActions.toggleRowSelection({ id }));
  }

  protected onSelectAll(): void {
    this.store.dispatch(IncidentListActions.selectAllRows());
  }

  protected onClearSelection(): void {
    this.store.dispatch(IncidentListActions.clearRowSelection());
  }

  protected isSelected(id: string): boolean {
    return this.selectedIds().includes(id);
  }

  protected openBulkRetryModal(): void {
    this.bulkForm.reset();
    this.showBulkRetryModal.set(true);
  }

  protected closeBulkRetryModal(): void {
    this.showBulkRetryModal.set(false);
    this.store.dispatch(IncidentListActions.clearBulkActionResult());
  }

  protected onSubmitBulkRetry(): void {
    this.store.dispatch(IncidentListActions.bulkRetry({
      filter: this.filter(),
      note: this.bulkForm.value.note?.trim() || undefined
    }));
  }

  protected getRowStatus(id: string): string {
    return this.rowActionStatus()[id] || 'idle';
  }

  protected getIncidentTypeLabel(type?: string): string {
    const map: Record<string, string> = {
      JOB_NO_RETRIES: 'Hết retry',
      IO_MAPPING_ERROR: 'Lỗi mapping',
      UNHANDLED_ERROR_EVENT: 'Lỗi chưa xử lý',
      CONDITION_ERROR: 'Lỗi điều kiện'
    };
    return map[type || ''] || type || '—';
  }
}
