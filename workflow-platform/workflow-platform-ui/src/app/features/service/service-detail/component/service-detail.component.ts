import { selectServiceDetailState } from '../store/service-detail.reducer';

import { Component, OnInit, OnDestroy, signal, computed, inject, effect } from '@angular/core'; import { CommonModule } from '@angular/common'; import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms'; import { ActivatedRoute, Router, RouterLink } from '@angular/router'; import { Store } from '@ngrx/store'; import { Subject } from 'rxjs'; import { finalize, takeUntil } from 'rxjs/operators'; import { ServiceDetailActions } from '../store/service-detail.action'; import { TopicService } from '../../../topic/services/topic.service';
import { ProcessDefinitionService } from '../../../process-definition/services/process-definition.service';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { WorkerTableComponent } from '../../share/ui/worker-table/worker-table.component';
import { ProcessDefinitionListQuery } from '../../../process-definition/process-definition-list/types/process-definition-list.interface';

type ActiveTab = 'topics' | 'processes' | 'workers' | 'jobs' | 'health-checks';

@Component({
    selector: 'app-service-detail',
    standalone: true,
    imports: [
        CommonModule,
        ReactiveFormsModule,
        RouterLink,
        DateRelativePipe,
        WorkerTableComponent
    ],
    templateUrl: './service-detail.component.html',
    styleUrl: './service-detail.component.scss'
})
export class ServiceDetailComponent implements OnInit, OnDestroy {
    private readonly store = inject(Store);
    private readonly route = inject(ActivatedRoute);
    private readonly router = inject(Router);
    private readonly fb = inject(FormBuilder);
    private readonly topicService = inject(TopicService);
    private readonly processService = inject(ProcessDefinitionService);
    protected readonly env = inject(EnvContextService);
    private readonly destroy$ = new Subject<void>();

    protected serviceId!: string;

    protected readonly activeTab = signal<ActiveTab>('topics');
    protected readonly showConfigModal = signal(false);
    protected readonly showIssueCredModal = signal(false);
    protected readonly showSecretModal = signal(false);
    protected readonly showSuspendModal = signal(false);
    protected readonly showUnregisterModal = signal(false);
    protected readonly isSecretCopied = signal(false);
    protected readonly showRevokeCredModal = signal(false);
    protected readonly revokingCredId = signal<string | null>(null);

    protected readonly configForm: FormGroup;
    protected readonly issueCredForm: FormGroup;
    protected readonly suspendForm: FormGroup;
    protected readonly unregisterForm: FormGroup;
    protected readonly revokeCredForm: FormGroup;

    protected readonly allTopics = signal<any[]>([]);
    protected readonly allProcesses = signal<any[]>([]);
    protected readonly selectedTopicIds = signal<Set<string>>(new Set());
    protected readonly selectedProcessIds = signal<Set<string>>(new Set());
    protected readonly topicsLoading = signal(false);
    protected readonly processesLoading = signal(false);

    private readonly state = this.store.selectSignal(selectServiceDetailState);

    protected readonly detail = computed(() => this.state()?.detail || null);
    protected readonly status = computed(() => this.state()?.status || 'idle');
    protected readonly actionStatus = computed(() => this.state()?.actionStatus || 'idle');
    protected readonly actionError = computed(() => this.state()?.actionError || null);
    protected readonly credential = computed(() => this.state()?.credential || null);
    protected readonly healthCheckResult = computed(() => this.state()?.healthCheckResult || null);

    protected readonly activeWorkers = computed(() => this.state()?.activeWorkers || []);
    protected readonly lockedJobs = computed(() => this.state()?.lockedJobs || []);
    protected readonly healthCheckHistory = computed(() => this.state()?.healthCheckHistory || []);

    protected readonly workersLoading = computed(() =>
        this.state()?.workersStatus === 'loading'
    );
    protected readonly workersError = computed(() =>
        this.state()?.workersError || null
    );

    protected readonly isLastCredential = computed(() =>
        ((this.detail() as any)?.credentials?.length ?? 0) === 1
    );

    protected readonly hasLockedJobs = computed(() =>
        (this.lockedJobs()?.length ?? 0) > 0
    );

    constructor() {
        this.configForm = this.fb.group({
            displayName: ['', Validators.required],
            description: [''],
            communicationMode: ['', Validators.required],
            maxConcurrentTasks: [10, Validators.required],
            maxTasksPerSecond: [5.0, Validators.required]
        });

        this.issueCredForm = this.fb.group({
            credentialType: ['api_key', Validators.required],
            expiresInDays: [90, [Validators.required, Validators.min(1)]],
            revokeExisting: [true]
        });

        this.suspendForm = this.fb.group({
            reason: ['', [Validators.required, Validators.minLength(10)]],
            confirm: [false, Validators.requiredTrue]
        });

        this.unregisterForm = this.fb.group({
            confirmId: ['', Validators.required],
            reason: ['', [Validators.required, Validators.minLength(10)]],
            confirm: [false, Validators.requiredTrue]
        });

        this.revokeCredForm = this.fb.group({
            reason: ['', [Validators.required, Validators.minLength(10)]],
            confirm: [false, Validators.requiredTrue]
        });

        // Effect 1: Sync config form khi detail load xong
        effect(() => {
            const d = this.detail();
            if (d) {
                this.configForm.patchValue({
                    displayName: (d as any).displayName,
                    description: (d as any).description,
                    communicationMode: (d as any).communicationMode,
                    maxConcurrentTasks: (d as any).maxConcurrentTasks,
                    maxTasksPerSecond: (d as any).maxTasksPerSecond
                }, { emitEvent: false });

                if ((d as any).permittedTopics) {
                    const ids = new Set<string>((d as any).permittedTopics.map((pt: any) => pt.topicId));
                    this.selectedTopicIds.set(ids);
                }
                if ((d as any).permittedProcesses) {
                    const ids = new Set<string>((d as any).permittedProcesses.map((pp: any) => pp.processDefinitionId));
                    this.selectedProcessIds.set(ids);
                }
            }
        }, { allowSignalWrites: true });

        // Effect 2: Auto show secret dialog khi có credential mới
        effect(() => {
            if (this.credential()) {
                this.isSecretCopied.set(false);
                this.showSecretModal.set(true);
            }
        }, { allowSignalWrites: true });

        // Effect 3: Đóng modals khi action succeeded
        effect(() => {
            if (this.actionStatus() === 'succeeded') {
                this.showConfigModal.set(false);
                this.showIssueCredModal.set(false);
                this.showSuspendModal.set(false);
                this.showUnregisterModal.set(false);
                this.showRevokeCredModal.set(false);
            }
        }, { allowSignalWrites: true });

        // Effect 4: Auto-load workers khi user click vào tab Workers
        effect(() => {
            const tab = this.activeTab();
            if (tab === 'workers' && this.serviceId) {
                this.store.dispatch(
                    ServiceDetailActions.loadWorkersForService({ serviceId: this.serviceId })
                );
            }
        });
    }

    ngOnInit(): void {
        this.serviceId = this.route.snapshot.paramMap.get('id') || '';
        if (this.serviceId) {
            this.store.dispatch(ServiceDetailActions.loadDetail({ id: this.serviceId }));
            this.loadAllTopics();
            this.loadAllProcesses();
        }
    }

    ngOnDestroy(): void {
        this.destroy$.next();
        this.destroy$.complete();
        this.store.dispatch(ServiceDetailActions.reset());
    }

    private loadAllTopics(): void {
        this.topicsLoading.set(true);
        this.topicService.list(1, 1000)
            .pipe(finalize(() => this.topicsLoading.set(false)), takeUntil(this.destroy$))
            .subscribe(res => this.allTopics.set(res.data || []));
    }

    private loadAllProcesses(): void {
        this.processesLoading.set(true);
        const query: ProcessDefinitionListQuery = {
            page: 1,
            pageSize: 100,
            sortBy: 'createdAt',
            sortDir: 'desc',
        };

        this.processService.processDefinitionList(
            this.env.current(),
            query
        ).pipe(finalize(() => this.processesLoading.set(false)), takeUntil(this.destroy$))
            .subscribe(res => this.allProcesses.set(res.data || []));
    }

    protected toggleTopic(id: string): void {
        this.selectedTopicIds.update(prev => {
            const next = new Set(prev);
            if (next.has(id)) next.delete(id);
            else next.add(id);
            return next;
        });
    }

    protected toggleProcess(id: string): void {
        this.selectedProcessIds.update(prev => {
            const next = new Set(prev);
            if (next.has(id)) next.delete(id);
            else next.add(id);
            return next;
        });
    }

    protected onSaveTopicPermissions(): void {
        this.store.dispatch(ServiceDetailActions.updateTopicPermissions({
            id: this.serviceId,
            request: { topicIds: Array.from(this.selectedTopicIds()) }
        }));
    }

    protected onSaveProcessPermissions(): void {
        this.store.dispatch(ServiceDetailActions.updateProcessPermissions({
            id: this.serviceId,
            request: { processDefinitionIds: Array.from(this.selectedProcessIds()) }
        }));
    }

    protected onHealthCheck(): void {
        this.store.dispatch(ServiceDetailActions.healthCheck({ id: this.serviceId }));
    }

    protected onRefreshWorkers(): void {
        this.store.dispatch(
            ServiceDetailActions.loadWorkersForService({ serviceId: this.serviceId })
        );
    }

    protected onViewJobsForWorker(workerId: string): void {
        this.router.navigate(['/jobs'], {
            queryParams: { workerInstanceId: workerId }
        });
    }

    protected openIssueCredModal(): void {
        this.issueCredForm.reset({ credentialType: 'api_key', expiresInDays: 90, revokeExisting: true });
        this.showIssueCredModal.set(true);
    }

    protected onIssueCredSubmit(): void {
        if (this.issueCredForm.invalid) return;
        this.store.dispatch(ServiceDetailActions.issueCredential({
            id: this.serviceId,
            request: this.issueCredForm.value
        }));
    }

    protected openRevokeCredModal(credId: string): void {
        this.revokingCredId.set(credId);
        this.revokeCredForm.reset({ reason: '', confirm: false });
        this.showRevokeCredModal.set(true);
    }

    protected onRevokeCredSubmit(): void {
        if (this.revokeCredForm.invalid) return;
        const credId = this.revokingCredId();
        if (!credId) return;

        this.store.dispatch(ServiceDetailActions.revokeCredential({
            id: this.serviceId,
            credId,
            reason: this.revokeCredForm.value.reason
        }));
    }

    protected openSuspendModal(): void {
        this.suspendForm.reset({ reason: '', confirm: false });
        this.showSuspendModal.set(true);
    }

    protected onSuspendSubmit(): void {
        if (this.suspendForm.invalid) return;
        this.store.dispatch(ServiceDetailActions.suspendService({
            id: this.serviceId,
            reason: this.suspendForm.value.reason
        }));
    }

    protected onActivate(): void {
        this.store.dispatch(ServiceDetailActions.activateService({ id: this.serviceId }));
    }

    protected onConfigSubmit(): void {
        if (this.configForm.invalid) return;
        this.store.dispatch(ServiceDetailActions.updateService({
            id: this.serviceId,
            request: this.configForm.value
        }));
    }

    protected openUnregisterModal(): void {
        this.unregisterForm.reset({ confirmId: '', reason: '', confirm: false });
        this.showUnregisterModal.set(true);
    }

    protected onUnregisterSubmit(): void {
        if (this.unregisterForm.invalid) return;
        const inputId = this.unregisterForm.value.confirmId;

        if (inputId !== this.detail()?.service.serviceId) {
            alert('Service ID mismatch');
            return;
        }
        if (this.hasLockedJobs()) {
            alert('Còn jobs đang locked. Không thể unregister.');
            return;
        }

        this.store.dispatch(ServiceDetailActions.unregisterService({
            id: this.serviceId,
            reason: this.unregisterForm.value.reason,
            confirmId: inputId
        }));

        setTimeout(() => this.router.navigate(['/services']), 500);
    }

    protected copySecret(text: string | null | undefined): void {
        if (text) navigator.clipboard.writeText(text);
    }

    protected getProgressClass(current: number, max: number): string {
        const ratio = current / (max || 1);
        if (ratio < 0.7) return 'progress-success';
        if (ratio < 0.9) return 'progress-warning';
        return 'progress-danger';
    }
}
