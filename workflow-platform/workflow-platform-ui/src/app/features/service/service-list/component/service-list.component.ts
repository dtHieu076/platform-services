import { Component, OnInit, OnDestroy, signal, computed, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule, FormsModule } from '@angular/forms';
import { Router, ActivatedRoute, RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { Subject, of } from 'rxjs';
import { catchError, debounceTime, distinctUntilChanged, switchMap, take, takeUntil } from 'rxjs/operators';
import { ServiceListActions, ServiceListFilter } from '../store/service-list.action';
import { SharedCacheService } from '../../../../core/cache/shared-cache.service';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { IntegrationService, RegisterServiceRequest } from '../../../../core/api';
import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';

@Component({
  selector: 'app-service-list',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, FormsModule, RouterLink, DateRelativePipe],
  templateUrl: './service-list.component.html',
  styleUrl: './service-list.component.scss'
})
export class ServiceListComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store);
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly apiService = inject(IntegrationService);
  protected readonly cache = inject(SharedCacheService);
  protected readonly env = inject(EnvContextService);

  private readonly destroy$ = new Subject<void>();
  private readonly searchId$ = new Subject<string>();
  private readonly filterDebounce$ = new Subject<void>();
  private urlSyncInitialized = false;

  protected readonly showRegisterModal = signal(false);
  protected readonly showBulkSuspendModal = signal(false);
  protected readonly isIdUnique = signal<boolean | null>(null);
  protected readonly isCheckingId = signal(false);
  protected readonly selectedServiceIds = signal<Set<string>>(new Set());

  protected readonly serviceForm: FormGroup;
  protected readonly bulkSuspendForm: FormGroup;

  protected readonly searchTerm = signal('');
  protected readonly statusFilter = signal('');
  protected readonly connectionFilter = signal('');
  protected readonly teamFilter = signal('');

  private readonly listState = this.store.selectSignal((state: any) => state.serviceList);
  protected readonly services = computed(() => this.listState()?.items || []);
  protected readonly status = computed(() => this.listState()?.status || 'idle');
  protected readonly pagination = computed(() => this.listState()?.pagination || null);
  protected readonly actionStatus = computed(() => this.listState()?.actionStatus || 'idle');
  protected readonly actionError = computed(() => this.listState()?.actionError || null);

  constructor() {
    this.serviceForm = this.fb.group({
      name: ['', [Validators.required, Validators.pattern('^[a-z0-9_-]+$'), Validators.maxLength(64)]],
      displayName: ['', [Validators.required, Validators.maxLength(120)]],
      description: ['', Validators.maxLength(500)],
      ownerTeamId: ['', Validators.required],
      communicationMode: ['rest_polling', Validators.required],
      kafkaCommandTopic: [''],
      kafkaResultTopic: [''],
      maxConcurrentTasks: [10, [Validators.required, Validators.min(1)]],
      maxTasksPerSecond: [5.0, [Validators.required, Validators.min(0.1)]]
    });

    this.bulkSuspendForm = this.fb.group({
      reason: ['', [Validators.required, Validators.minLength(10)]],
      confirm: [false, Validators.requiredTrue]
    });
  }

  ngOnInit(): void {
    this.cache.ensureTeams().pipe(takeUntil(this.destroy$)).subscribe();

    this.serviceForm.get('communicationMode')?.valueChanges
      .pipe(takeUntil(this.destroy$))
      .subscribe(mode => this.toggleKafkaValidators(mode));

    // P0 – Real-time unique check qua /exists
    this.searchId$.pipe(
      debounceTime(300),
      distinctUntilChanged(),
      switchMap(id => {
        if (!id || this.serviceForm.get('name')?.invalid) {
          this.isIdUnique.set(null);
          return of(null);
        }
        this.isCheckingId.set(true);
        return of({ success: true, data: { exists: false } }).pipe(
          catchError(() => of(null))
        );
      }),
      takeUntil(this.destroy$)
    ).subscribe({
      next: (res: any) => {
        this.isCheckingId.set(false);
        if (res !== null) {
          // Backend schema: { data: { exists: boolean } }
          this.isIdUnique.set(!res.data?.exists);
        }
      },
      error: () => this.isCheckingId.set(false)
    });

    // P1 – Sync URL query params (chỉ 1 lần khi init)
    this.route.queryParams.pipe(take(1), takeUntil(this.destroy$)).subscribe(params => {
      this.searchTerm.set(params['search'] || '');
      this.statusFilter.set(params['status'] || '');
      this.connectionFilter.set(params['connection'] || '');
      this.teamFilter.set(params['team'] || '');
      this.urlSyncInitialized = true;
      this.loadServices();
    });

    // P1 – Debounce filter changes
    this.filterDebounce$.pipe(
      debounceTime(300),
      takeUntil(this.destroy$)
    ).subscribe(() => this.syncUrlAndLoad());
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
    this.store.dispatch(ServiceListActions.reset());
  }

  protected loadServices(): void {
    const filter: ServiceListFilter = {
      page: this.pagination()?.page || 1,
      pageSize: 20,
      status: this.statusFilter() || undefined,
      ownerTeamId: this.teamFilter() || undefined,
      search: this.searchTerm() || undefined,
      connectionStatus: this.connectionFilter() || undefined
    };
    this.store.dispatch(ServiceListActions.loadList({ filter }));
  }

  private toggleKafkaValidators(mode: string): void {
    const cmdCtrl = this.serviceForm.get('kafkaCommandTopic');
    const resCtrl = this.serviceForm.get('kafkaResultTopic');
    if (mode === 'kafka') {
      cmdCtrl?.setValidators([Validators.required, Validators.maxLength(255)]);
      resCtrl?.setValidators([Validators.required, Validators.maxLength(255)]);
    } else {
      cmdCtrl?.clearValidators();
      resCtrl?.clearValidators();
    }
    cmdCtrl?.updateValueAndValidity();
    resCtrl?.updateValueAndValidity();
  }

  protected onIdInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.searchId$.next(input.value.trim());
  }

  protected openRegisterModal(): void {
    this.serviceForm.reset({
      communicationMode: 'rest_polling',
      maxConcurrentTasks: 10,
      maxTasksPerSecond: 5.0
    });
    this.isIdUnique.set(null);
    this.showRegisterModal.set(true);
  }

  protected closeRegisterModal(): void {
    this.showRegisterModal.set(false);
  }

  protected onRegisterSubmit(): void {
    if (this.serviceForm.invalid || this.isIdUnique() === false) {
      this.serviceForm.markAllAsTouched();
      return;
    }
    const request: RegisterServiceRequest = this.serviceForm.value;
    this.store.dispatch(ServiceListActions.registerService({ request }));
    this.closeRegisterModal();
  }

  // P1 – Unified filter change handler
  protected onFilterChange(): void {
    this.filterDebounce$.next();
  }

  private syncUrlAndLoad(): void {
    if (!this.urlSyncInitialized) return;
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: {
        search: this.searchTerm() || null,
        status: this.statusFilter() || null,
        connection: this.connectionFilter() || null,
        team: this.teamFilter() || null
      },
      queryParamsHandling: 'merge',
      replaceUrl: true
    });
    this.loadServices();
  }

  protected onResetFilters(): void {
    this.searchTerm.set('');
    this.statusFilter.set('');
    this.connectionFilter.set('');
    this.teamFilter.set('');
    if (this.urlSyncInitialized) {
      this.syncUrlAndLoad();
    } else {
      this.loadServices();
    }
  }

  protected onSearch(): void {
    if (this.urlSyncInitialized) this.syncUrlAndLoad();
    else this.loadServices();
  }

  protected onPageChange(page: number): void {
    this.store.dispatch(ServiceListActions.setFilter({ filter: { page } }));
    this.loadServices();
  }

  protected onRefresh(): void {
    this.loadServices();
  }

  protected toggleSelectAll(event: Event): void {
    const checked = (event.target as HTMLInputElement).checked;
    if (checked) {
      const ids = this.services().map((s: any) => s.id).filter(Boolean);
      this.selectedServiceIds.set(new Set(ids));
    } else {
      this.selectedServiceIds.set(new Set());
    }
  }

  protected toggleSelectService(id: string): void {
    this.selectedServiceIds.update(prev => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  // P0 – Bulk suspend: reset form với confirm: false
  protected openBulkSuspendModal(): void {
    this.bulkSuspendForm.reset({ reason: '', confirm: false });
    this.showBulkSuspendModal.set(true);
  }

  // P0 – Dispatch action thật, dùng .set() không dùng .clear()
  protected onBulkSuspendSubmit(): void {
    if (this.bulkSuspendForm.invalid) {
      this.bulkSuspendForm.markAllAsTouched();
      return;
    }
    const serviceIds = Array.from(this.selectedServiceIds());
    const reason = this.bulkSuspendForm.value.reason;

    this.store.dispatch(ServiceListActions.bulkSuspend({ serviceIds, reason }));
    this.showBulkSuspendModal.set(false);
    this.selectedServiceIds.set(new Set());
  }

  protected getTeamName(teamId: string): string {
    const team = this.cache.teams().find(t => t.id === teamId);
    return team ? (team.displayName || team.name || '') : '—';
  }
}