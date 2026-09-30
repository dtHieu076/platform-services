import { Component, OnInit, OnDestroy, signal, computed, inject, effect } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule, FormsModule } from '@angular/forms';
import { Router, ActivatedRoute, RouterLink } from '@angular/router'; import { Store } from '@ngrx/store';
import { Subject, of } from 'rxjs';
import { catchError, debounceTime, distinctUntilChanged, switchMap, take, takeUntil } from 'rxjs/operators';
import { ServiceListActions } from '../store/service-list.action';
import { selectServiceListState } from '../store/service-list.reducer';
import { ServiceCommunicationMode, ServiceConnectionStatus, ServiceLifecycleStatus, ServiceListItemResponse } from '../../models';
import { ServiceListQuery } from '../types/service-list.interface';
import { SharedCacheService } from '../../../../core/cache/shared-cache.service';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { IntegrationService } from '../../services/integration.service';
import { RegisterServiceRequest } from '../../models/index';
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
    protected readonly statusFilter = signal<ServiceLifecycleStatus | ''>('');
    protected readonly connectionFilter = signal<ServiceConnectionStatus | ''>('');
    protected readonly teamFilter = signal('');

    private readonly listState = this.store.selectSignal(selectServiceListState);

    protected readonly services = computed<ServiceListItemResponse[]>(() => this.listState().items);
    protected readonly status = computed(() => this.listState().status);
    protected readonly pagination = computed(() => this.listState().pagination);
    protected readonly error = computed(() => this.listState().error);
    protected readonly actionStatus = computed(() => this.listState().actionStatus);
    protected readonly actionError = computed(() => this.listState().actionError);

    protected readonly registeredService =
        computed(() =>
            this.listState().registeredService
        );

    protected readonly isKafkaMode =
        computed(
            () =>
                this.serviceForm
                    .get('communicationMode')
                    ?.value === 'kafka'
        );

    constructor() {
        this.serviceForm = this.fb.group({
            serviceId: [
                '',
                [
                    Validators.required,
                    Validators.minLength(3),
                    Validators.maxLength(64),
                    Validators.pattern(
                        '^[a-z0-9_-]+$'
                    ),
                ],
            ],
            displayName: [
                '',
                [
                    Validators.required,
                    Validators.minLength(2),
                    Validators.maxLength(120),
                ],
            ],
            description: [
                '',
                [
                    Validators.required,
                    Validators.maxLength(500),
                ],
            ],
            ownerTeamId: [
                '',
                Validators.required,
            ],
            communicationMode: [
                'rest_polling',
                Validators.required,
            ],
            kafkaCommandTopic: [''],
            kafkaResultTopic: [''],
            maxConcurrentTasks: [
                null,
                [
                    Validators.required,
                    Validators.min(1),
                ],
            ],
            maxTasksPerSecond: [
                null,
                [
                    Validators.required,
                    Validators.min(0.01),
                ],
            ],
        });

        this.bulkSuspendForm = this.fb.group({
            reason: [
                '',
                [
                    Validators.required,
                    Validators.minLength(10),
                ],
            ],
            confirm: [
                false,
                Validators.requiredTrue,
            ],
        });

        effect(
            () => {
                const registered =
                    this.registeredService();

                if (
                    registered
                    && this.showRegisterModal()
                ) {
                    this.showRegisterModal.set(false);
                    this.resetRegisterForm();
                }
            },
            {
                allowSignalWrites: true,
            }
        );
    }

    ngOnInit(): void {
        this.cache.ensureTeams().pipe(takeUntil(this.destroy$)).subscribe();

        // P0 – Real-time unique check qua /exists
        this.searchId$
            .pipe(
                debounceTime(300),
                distinctUntilChanged(),
                switchMap(serviceId => {
                    const serviceIdControl =
                        this.serviceForm.get(
                            'serviceId'
                        );

                    if (
                        !serviceId
                        || serviceIdControl?.invalid
                    ) {
                        this.isCheckingId.set(false);
                        this.isIdUnique.set(null);
                        return of(null);
                    }

                    this.isCheckingId.set(true);

                    return this.apiService
                        .integrationCheckAvailability(
                            this.env.current(),
                            serviceId
                        )
                        .pipe(
                            catchError(() => {
                                this.isCheckingId.set(
                                    false
                                );
                                this.isIdUnique.set(
                                    null
                                );

                                return of(null);
                            })
                        );
                }),
                takeUntil(this.destroy$)
        )
            .subscribe(response => {
                this.isCheckingId.set(false);

                if (!response?.data) {
                    return;
                }

                this.isIdUnique.set(
                    response.data.available
                );

                const control =
                    this.serviceForm.get(
                        'serviceId'
                    );

                if (!response.data.available) {
                    control?.setErrors({
                        ...(control.errors ?? {}),
                        serviceIdExists: true,
                    });

                    return;
                }

                if (
                    control?.hasError(
                        'serviceIdExists'
                    )
                ) {
                    const errors = {
                        ...(control.errors ?? {}),
                    };

                    delete errors[
                        'serviceIdExists'
                    ];

                    control.setErrors(
                        Object.keys(errors).length
                            ? errors
                            : null
                    );
                }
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

        this.serviceForm
            .get('communicationMode')
            ?.valueChanges
            .pipe(
                distinctUntilChanged(),
                takeUntil(this.destroy$)
            )
            .subscribe(mode => {
                this.configureTransportValidators(
                    mode as ServiceCommunicationMode
                );
            });

        this.configureTransportValidators(
            'rest_polling'
        );
    }

    ngOnDestroy(): void {
        this.destroy$.next();
        this.destroy$.complete();
        this.store.dispatch(ServiceListActions.reset());
    }

    private loadServices(overrides: Partial<ServiceListQuery> = {}): void {
        const current = this.listState().filter;

        const filter: ServiceListQuery = {
            ...current,
            ...overrides,
            page: overrides.page ?? current.page ?? 1,
            pageSize: overrides.pageSize ?? current.pageSize ?? 20,
            search: this.normalizeText(this.searchTerm()),
            status: this.statusFilter() || undefined,
            ownerTeamId: this.teamFilter() || undefined,
            connectionStatus: this.connectionFilter() || undefined,
        };

        this.store.dispatch(ServiceListActions.loadList({ filter }));
    }

    private normalizeText(value: string): string | undefined {
        const normalized = value.trim();
        return normalized.length > 0 ? normalized : undefined;
    }

    protected onIdInput(
        event: Event
    ): void {
        const input =
            event.target as HTMLInputElement;

        const serviceId =
            input.value
                .trim()
                .toLowerCase();

        if (input.value !== serviceId) {
            this.serviceForm
                .get('serviceId')
                ?.setValue(
                    serviceId,
                    {
                        emitEvent: false,
                    }
                );
        }

        this.isIdUnique.set(null);
        this.searchId$.next(serviceId);
    }

    protected openRegisterModal(): void {
        this.resetRegisterForm();
    this.isIdUnique.set(null);
        this.isCheckingId.set(false);
    this.showRegisterModal.set(true);
    }

    protected closeRegisterModal(): void {
        if (
            this.actionStatus()
            === 'loading'
        ) {
            return;
        }

    this.showRegisterModal.set(false);
        this.resetRegisterForm();
    }

    protected onRegisterSubmit(): void {
        if (
            this.actionStatus()
            === 'loading'
        ) {
            return;
        }

        if (
            this.serviceForm.invalid
            || this.isCheckingId()
            || this.isIdUnique() !== true
        ) {
            this.serviceForm
                .markAllAsTouched();

            return;
    }

        const value =
            this.serviceForm.getRawValue();

        const communicationMode: ServiceCommunicationMode =
            value.communicationMode;

        const request:
            RegisterServiceRequest = {
            serviceId:
                value.serviceId.trim(),
            displayName:
                value.displayName.trim(),
            description:
                value.description.trim(),
            ownerTeamId:
                value.ownerTeamId,
            communicationMode,
            transportConfiguration:
                communicationMode
                    === 'kafka'
                    ? {
                        commandTopic:
                            value.kafkaCommandTopic.trim(),
                        resultTopic:
                            value.kafkaResultTopic.trim(),
                    }
                    : null,
            loadLimits: {
                maxConcurrentTasks:
                    Number(
                        value.maxConcurrentTasks
                    ),
                maxTasksPerSecond:
                    Number(
                        value.maxTasksPerSecond
                    ),
            },
        };

        this.store.dispatch(
            ServiceListActions
                .registerService({
                    request,
                })
        );
    }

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
        this.loadServices({
            page: 1,
        });
    }

    protected onPageChange(
        page: number
    ): void {
        const pagination = this.pagination();

        if (
            page < 1
            || (
                pagination?.totalPages
                && page > pagination.totalPages
            )
        ) {
            return;
        }

        this.loadServices({
            page,
        });
    }


    protected onRefresh(): void {
        this.loadServices();
    }

    protected toggleSelectAll(
        event: Event
    ): void {
        const checked =
            (event.target as HTMLInputElement)
                .checked;

        if (!checked) {
            this.selectedServiceIds.set(
                new Set()
            );
            return;
        }

        this.selectedServiceIds.set(
            new Set(
                this.services().map(
                    service => service.id
                )
            )
        );
    }

    protected toggleSelectService(id: string): void {
        this.selectedServiceIds.update(prev => {
            const next = new Set(prev);
            if (next.has(id)) next.delete(id);
            else next.add(id);
            return next;
        });
    }

    protected openBulkSuspendModal(): void {
        this.bulkSuspendForm.reset({ reason: '', confirm: false });
        this.showBulkSuspendModal.set(true);
    }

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

    protected onStatusChange(
        value: string
    ): void {
        this.statusFilter.set(
            value as ServiceLifecycleStatus | ''
        );

        this.loadServices({
            page: 1,
        });
    }

    protected onConnectionChange(
        value: string
    ): void {
        this.connectionFilter.set(
            value as ServiceConnectionStatus | ''
        );

        this.loadServices({
            page: 1,
        });
    }

    protected onTeamChange(
        value: string
    ): void {
        this.teamFilter.set(value);

        this.loadServices({
            page: 1,
        });
    }

    private configureTransportValidators(
        mode: ServiceCommunicationMode
    ): void {
        const commandTopic =
            this.serviceForm.get(
                'kafkaCommandTopic'
            );

        const resultTopic =
            this.serviceForm.get(
                'kafkaResultTopic'
            );

        if (mode === 'kafka') {
            const kafkaValidators = [
                Validators.required,
                Validators.maxLength(255),
            ];

            commandTopic?.setValidators(
                kafkaValidators
            );

            resultTopic?.setValidators(
                kafkaValidators
            );
        } else {
            commandTopic?.clearValidators();
            resultTopic?.clearValidators();

            commandTopic?.setValue(
                '',
                {
                    emitEvent: false,
                }
            );

            resultTopic?.setValue(
                '',
                {
                    emitEvent: false,
                }
            );
        }

        commandTopic?.updateValueAndValidity({
            emitEvent: false,
        });

        resultTopic?.updateValueAndValidity({
            emitEvent: false,
        });
    }

    private resetRegisterForm(): void {
        this.serviceForm.reset({
            serviceId: '',
            displayName: '',
            description: '',
            ownerTeamId: '',
            communicationMode:
                'rest_polling',
            kafkaCommandTopic: '',
            kafkaResultTopic: '',
            maxConcurrentTasks: null,
            maxTasksPerSecond: null,
        });

        this.configureTransportValidators(
            'rest_polling'
        );

        this.isIdUnique.set(null);
        this.isCheckingId.set(false);
    }
}