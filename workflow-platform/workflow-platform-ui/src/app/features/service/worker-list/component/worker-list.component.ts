import { selectWorkerListState } from '../store/worker-list.reducer';

import { Component, OnInit, OnDestroy, signal, computed, inject, effect } from '@angular/core'; import { CommonModule } from '@angular/common'; import { FormsModule } from '@angular/forms'; import { Router, ActivatedRoute } from '@angular/router'; import { Store } from '@ngrx/store'; import { Subject } from 'rxjs'; import { debounceTime, takeUntil, take, finalize } from 'rxjs/operators';  import { WorkerListActions } from '../store/worker-list.action'; import { WorkerListFilter } from '../types/worker-list.state'; import { EnvContextService } from '../../../../core/context/env-context.service'; import { IntegrationService } from '../../services/integration.service';
import { WorkerResponse } from '../../models/index';
import { TopicService } from '../../../topic/services/topic.service';
import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { WorkerTableComponent } from '../../share/ui/worker-table/worker-table.component';
/**
 * Trang standalone quản lý toàn bộ Worker instances cross-service (US-076).
 *
 * Route: /services/workers
 * Actor: Platform Admin, DevOps
 * Auth: JWT only (BR-052) — Service X-Api-Key không được phép truy cập
 *
 * Kiến trúc filter:
 *  - Server-side (dispatch loadWorkers): serviceId, topic
 *  - Client-side (compute local): search, version, zone
 *
 * Auto-refresh:
 *  - Mặc định OFF (US-076 Scenario 8)
 *  - Interval 30s, dùng setInterval điều khiển bởi Angular effect
 *  - Smooth update — trackBy workerId trong worker-table
 */
@Component({
    selector: 'app-worker-list',
    standalone: true,
    imports: [CommonModule, FormsModule, WorkerTableComponent, DateRelativePipe],
    templateUrl: './worker-list.component.html',
    styleUrl: './worker-list.component.scss'
})
export class WorkerListComponent implements OnInit, OnDestroy {
    private readonly store = inject(Store);
    private readonly router = inject(Router);
    private readonly route = inject(ActivatedRoute);
    private readonly integrationService = inject(IntegrationService);
    private readonly topicService = inject(TopicService);
    protected readonly env = inject(EnvContextService);

    private readonly destroy$ = new Subject<void>();
    private readonly searchDebounce$ = new Subject<string>();
    private autoRefreshTimer?: ReturnType<typeof setInterval>;
    private urlSyncInitialized = false;

    // ============================================================
    // State signals
    // ============================================================
    private readonly listState = this.store.selectSignal(selectWorkerListState);

    protected readonly workers = computed<WorkerResponse[]>(
        () => this.listState()?.workers ?? []
    );
    protected readonly status = computed(
        () => this.listState()?.status ?? 'idle'
    );
    protected readonly error = computed(() => this.listState()?.error ?? null);
    protected readonly lastLoadedAt = computed(
        () => this.listState()?.lastLoadedAt ?? null
    );

    // ============================================================
    // Server-side filter signals
    // ============================================================
    protected readonly filterServiceId = signal<string>('');
    protected readonly filterTopic = signal<string>('');

    // ============================================================
    // Client-side filter signals
    // ============================================================
    protected readonly filterSearch = signal<string>('');
    protected readonly filterVersion = signal<string>('');
    protected readonly filterZone = signal<string>('');

    // ============================================================
    // UI toggle signals
    // ============================================================
    protected readonly groupByVersion = signal<boolean>(false);
    protected readonly autoRefreshEnabled = signal<boolean>(false);

    // ============================================================
    // Dropdown data (nạp 1 lần khi mở trang)
    // ============================================================
    protected readonly servicesList = signal<any[]>([]);
    protected readonly topicsList = signal<any[]>([]);
    protected readonly dropdownsLoading = signal<boolean>(false);

    // ============================================================
    // Computed: workers sau khi apply client-side filter
    // ============================================================
    protected readonly filteredWorkers = computed<WorkerResponse[]>(() => {
        const list = this.workers();
        const search = this.filterSearch().trim().toLowerCase();
        const version = this.filterVersion();
        const zone = this.filterZone();

        if (!search && !version && !zone) return list;

        return list.filter((w: any) => {
            // Search: match Worker ID hoặc Pod Name (US-076 Scenario 6)
            if (search) {
                const wid = (w.workerId || '').toLowerCase();
                const pod = (w.metadata?.podName || '').toLowerCase();
                if (!wid.includes(search) && !pod.includes(search)) return false;
            }
            if (version && w.metadata?.version !== version) return false;
            if (zone && w.metadata?.zone !== zone) return false;
            return true;
        });
    });

    // ============================================================
    // Computed: distinct values cho dropdown Version + Zone
    //   (compute từ workers đã load thay vì gọi API riêng)
    // ============================================================
    protected readonly distinctVersions = computed<string[]>(() => {
        const set = new Set<string>();
        this.workers().forEach((w: any) => {
            const v = w.metadata?.version;
            if (v) set.add(v);
        });
        return Array.from(set).sort();
    });

    protected readonly distinctZones = computed<string[]>(() => {
        const set = new Set<string>();
        this.workers().forEach((w: any) => {
            const z = w.metadata?.zone;
            if (z) set.add(z);
        });
        return Array.from(set).sort();
    });

    // ============================================================
    // Computed: summary counts hiển thị dưới header
    // ============================================================
    protected readonly totalCount = computed(() => this.workers().length);
    protected readonly filteredCount = computed(() => this.filteredWorkers().length);
    protected readonly isFiltering = computed(
        () => this.totalCount() !== this.filteredCount()
    );

    constructor() {
        // ------------------------------------------------------------
        // Effect 1: Auto-refresh interval control
        //   Bật toggle → tạo setInterval
        //   Tắt toggle → clear
        //   Component destroy → clear (trong ngOnDestroy)
        // ------------------------------------------------------------
        effect(() => {
            const enabled = this.autoRefreshEnabled();

            // Luôn clear trước để tránh double timer
            if (this.autoRefreshTimer) {
                clearInterval(this.autoRefreshTimer);
                this.autoRefreshTimer = undefined;
            }

            if (enabled) {
                this.autoRefreshTimer = setInterval(() => {
                    this.dispatchLoad();
                }, this.listState()?.autoRefreshIntervalMs ?? 30_000);
            }
        });
    }

    ngOnInit(): void {
        // ------------------------------------------------------------
        // Setup search debounce — client-side filter, không dispatch action
        //   (chỉ update signal → computed filteredWorkers rerun)
        // ------------------------------------------------------------
        this.searchDebounce$
            .pipe(debounceTime(300), takeUntil(this.destroy$))
            .subscribe((val) => this.filterSearch.set(val));

        // Nạp dropdowns 1 lần
        this.loadDropdowns();

        // Sync filter từ URL query params (nếu có)
        this.route.queryParams.pipe(take(1), takeUntil(this.destroy$)).subscribe((params) => {
            this.filterServiceId.set(params['serviceId'] || '');
            this.filterTopic.set(params['topic'] || '');
            this.filterSearch.set(params['search'] || '');
            this.filterVersion.set(params['version'] || '');
            this.filterZone.set(params['zone'] || '');
            this.groupByVersion.set(params['group'] === 'version');

            this.urlSyncInitialized = true;
            this.dispatchLoad();
        });
    }

    ngOnDestroy(): void {
        if (this.autoRefreshTimer) clearInterval(this.autoRefreshTimer);
        this.destroy$.next();
        this.destroy$.complete();
        this.store.dispatch(WorkerListActions.reset());
    }

    // ============================================================
    // Load dropdown data
    // ============================================================
    private loadDropdowns(): void {
        this.dropdownsLoading.set(true);

        // Nạp danh sách services
        this.integrationService
            .integrationLookupServices(this.env.current(), undefined, 100)
            .pipe(takeUntil(this.destroy$))
            .subscribe({
                next: (res) => this.servicesList.set(res.data || []),
                error: () => this.servicesList.set([])
            });

        // Nạp danh sách topics
        this.topicService
            .list(1, 500)
            .pipe(
                finalize(() => this.dropdownsLoading.set(false)),
                takeUntil(this.destroy$)
            )
            .subscribe({
                next: (res) => this.topicsList.set(res.data || []),
                error: () => this.topicsList.set([])
            });
    }

    // ============================================================
    // Dispatch load — build filter từ signals, gửi lên effect
    // ============================================================
    private dispatchLoad(): void {
        const filter: WorkerListFilter = {
            serviceId: this.filterServiceId() || undefined,
            topic: this.filterTopic() || undefined,
            environment: this.env.current()
        };
        this.store.dispatch(WorkerListActions.loadWorkers({ filter }));
    }

    // ============================================================
    // Handler: server-side filter change
    //   (dropdown Service, Topic) → dispatch loadWorkers
    // ============================================================
    protected onServerFilterChange(): void {
        this.syncUrlParams();
        this.dispatchLoad();
    }

    // ============================================================
    // Handler: client-side filter change
    //   (search, version, zone) → chỉ update URL, không load
    // ============================================================
    protected onClientFilterChange(): void {
        this.syncUrlParams();
    }

    protected onSearchInput(event: Event): void {
        const value = (event.target as HTMLInputElement).value;
        this.searchDebounce$.next(value);
        // URL sync sẽ chạy khi filterSearch signal update (~300ms sau)
        setTimeout(() => this.syncUrlParams(), 350);
    }

    // ============================================================
    // Reset toàn bộ filter về default
    // ============================================================
    protected onResetFilters(): void {
        this.filterServiceId.set('');
        this.filterTopic.set('');
        this.filterSearch.set('');
        this.filterVersion.set('');
        this.filterZone.set('');
        this.groupByVersion.set(false);
        this.syncUrlParams();
        this.dispatchLoad();
    }

    // ============================================================
    // Manual refresh
    // ============================================================
    protected onManualRefresh(): void {
        this.dispatchLoad();
    }

    // ============================================================
    // Toggle handlers
    // ============================================================
    protected toggleGroupByVersion(): void {
        this.groupByVersion.update((v) => !v);
        this.syncUrlParams();
    }

    protected toggleAutoRefresh(): void {
        this.autoRefreshEnabled.update((v) => !v);
        // Không sync URL cho auto-refresh — đây là preference tạm thời
        // Nếu user reload page thì reset về OFF (đúng tài liệu default)
    }

    // ============================================================
    // Sync filter state → URL query params (dùng cho deep-link, back button)
    // ============================================================
    private syncUrlParams(): void {
        if (!this.urlSyncInitialized) return;

        this.router.navigate([], {
            relativeTo: this.route,
            queryParams: {
                serviceId: this.filterServiceId() || null,
                topic: this.filterTopic() || null,
                search: this.filterSearch() || null,
                version: this.filterVersion() || null,
                zone: this.filterZone() || null,
                group: this.groupByVersion() ? 'version' : null
            },
            queryParamsHandling: 'merge',
            replaceUrl: true
        });
    }

    // ============================================================
    // Handler: click "View Related Jobs" trong drawer worker
    //   (US-076 Scenario 7 — trace ngược từ Job)
    // ============================================================
    protected onViewJobsForWorker(workerId: string): void {
        this.router.navigate(['/jobs'], {
            queryParams: { workerInstanceId: workerId }
        });
    }
}
