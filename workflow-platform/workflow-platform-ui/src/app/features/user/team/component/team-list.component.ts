import {
    ChangeDetectionStrategy,
    Component,
    OnDestroy,
    OnInit,
    effect,
    inject,
    signal,
} from '@angular/core';

import {
    CommonModule,
} from '@angular/common';

import {
    FormBuilder,
    FormsModule,
    ReactiveFormsModule,
    Validators,
} from '@angular/forms';

import {
    Store,
} from '@ngrx/store';

import {
    TranslatePipe,
} from '@ngx-translate/core';

import {
    Subject,
    debounceTime,
    distinctUntilChanged,
    takeUntil,
} from 'rxjs';

import {
    CreateTeamRequest,
    TeamLifecycleStatus,
    TeamPageSize,
    TeamSortDirection,
    TeamSortField,
} from '../contracts';

import {
    TeamListActions,
} from '../store/team-list.action';

import {
    selectTeamCreateError,
    selectTeamCreateStatus,
    selectTeamListError,
    selectTeamListFilter,
    selectTeamListItems,
    selectTeamListPagination,
    selectTeamListStatus,
} from '../store/team-list.reducer';

interface ValidationErrorDetail {
    field?: unknown;
    message?: unknown;
}

@Component({
    selector: 'app-team-list',
    standalone: true,
    imports: [
        CommonModule,
        FormsModule,
        ReactiveFormsModule,
        TranslatePipe,
    ],
    templateUrl:
        './team-list.component.html',
    styleUrl:
        './team-list.component.scss',
    changeDetection:
        ChangeDetectionStrategy.OnPush,
})
export class TeamListComponent
    implements OnInit, OnDestroy {

    private readonly store =
        inject(Store);

    private readonly formBuilder =
        inject(FormBuilder);

    private readonly destroy$ =
        new Subject<void>();

    private readonly search$ =
        new Subject<string>();

    protected readonly items =
        this.store.selectSignal(
            selectTeamListItems,
        );

    protected readonly pagination =
        this.store.selectSignal(
            selectTeamListPagination,
        );

    protected readonly filter =
        this.store.selectSignal(
            selectTeamListFilter,
        );

    protected readonly status =
        this.store.selectSignal(
            selectTeamListStatus,
        );

    protected readonly error =
        this.store.selectSignal(
            selectTeamListError,
        );

    protected readonly createStatus =
        this.store.selectSignal(
            selectTeamCreateStatus,
        );

    protected readonly createError =
        this.store.selectSignal(
            selectTeamCreateError,
        );

    protected readonly createModalOpen =
        signal(false);

    protected readonly createSubmitted =
        signal(false);

    protected searchTerm = '';

    protected readonly createForm =
        this.formBuilder.nonNullable.group({
            displayName: [
                '',
                [
                    Validators.required,
                    Validators.minLength(2),
                    Validators.maxLength(120),
                ],
            ],
            name: [
                '',
                [
                    Validators.maxLength(64),
                    Validators.pattern(
                        /^[a-z0-9_-]*$/,
                    ),
                ],
            ],
            description: [
                '',
                [
                    Validators.maxLength(500),
                ],
            ],
        });

    constructor() {
        effect(() => {
            if (
                this.createStatus()
                !== 'succeeded'
            ) {
                return;
            }

            this.closeCreateModal();
        });

        effect(() => {
            const error =
                this.createError();

            if (!error) {
                return;
            }

            this.applyServerFieldErrors(
                error.code,
                error.message,
                error.details,
            );
        });
    }

    ngOnInit(): void {
        const currentFilter =
            this.filter();

        this.searchTerm =
            currentFilter.search ?? '';

        this.search$
            .pipe(
                debounceTime(300),
                distinctUntilChanged(),
                takeUntil(this.destroy$),
            )
            .subscribe(search => {
                const normalized =
                    search.trim();

                this.store.dispatch(
                    TeamListActions
                        .changeSearch({
                            search:
                                normalized.length > 0
                                    ? normalized
                                    : undefined,
                        }),
                );
            });

        this.store.dispatch(
            TeamListActions.loadList({
                filter: currentFilter,
            }),
        );
    }

    ngOnDestroy(): void {
        this.destroy$.next();
        this.destroy$.complete();

        this.store.dispatch(
            TeamListActions.reset(),
        );
    }

    protected openCreateModal(): void {
        this.createSubmitted.set(false);

        this.createForm.reset({
            displayName: '',
            name: '',
            description: '',
        });

        this.store.dispatch(
            TeamListActions
                .clearCreateState(),
        );

        this.createModalOpen.set(true);
    }

    protected closeCreateModal(): void {
        if (
            this.createStatus()
            === 'loading'
        ) {
            return;
        }

        this.createModalOpen.set(false);
        this.createSubmitted.set(false);

        this.createForm.reset({
            displayName: '',
            name: '',
            description: '',
        });

        this.store.dispatch(
            TeamListActions
                .clearCreateState(),
        );
    }

    protected submitCreate(): void {
        this.createSubmitted.set(true);

        this.clearServerErrors();

        if (this.createForm.invalid) {
            this.createForm
                .markAllAsTouched();

            return;
        }

        const raw =
            this.createForm
                .getRawValue();

        const displayName =
            raw.displayName
                .replace(/\s+/g, ' ')
                .trim();

        const name =
            raw.name.trim();

        const description =
            raw.description.trim();

        const request:
            CreateTeamRequest = {
                displayName,
                description:
                    description.length > 0
                        ? description
                        : null,
                ...(name.length > 0
                    ? { name }
                    : {}),
            };

        this.store.dispatch(
            TeamListActions.createTeam({
                request,
            }),
        );
    }

    protected isFieldInvalid(
        field:
            | 'displayName'
            | 'name'
            | 'description',
    ): boolean {
        const control =
            this.createForm.controls[field];

        return (
            control.invalid
            && (
                control.touched
                || this.createSubmitted()
            )
        );
    }

    protected fieldError(
        field:
            | 'displayName'
            | 'name'
            | 'description',
    ): string | null {
        const control =
            this.createForm.controls[field];

        if (!this.isFieldInvalid(field)) {
            return null;
        }

        const serverError =
            control.getError('server');

        if (
            typeof serverError
            === 'string'
        ) {
            return serverError;
        }

        if (
            control.hasError('required')
        ) {
            return 'Tên hiển thị là bắt buộc.';
        }

        if (
            control.hasError('minlength')
        ) {
            return 'Tên hiển thị phải có ít nhất 2 ký tự.';
        }

        if (
            control.hasError('maxlength')
        ) {
            if (field === 'name') {
                return 'Slug không được vượt quá 64 ký tự.';
            }

            if (
                field
                === 'description'
            ) {
                return 'Mô tả không được vượt quá 500 ký tự.';
            }

            return 'Tên hiển thị không được vượt quá 120 ký tự.';
        }

        if (
            control.hasError('pattern')
        ) {
            return 'Slug chỉ được chứa chữ thường, chữ số, dấu gạch ngang và dấu gạch dưới.';
        }

        return 'Dữ liệu không hợp lệ.';
    }

    protected formLevelError():
        string | null {
        const error =
            this.createError();

        if (!error) {
            return null;
        }

        if (
            this.errorCodeTargetsField(
                error.code,
            )
        ) {
            return null;
        }

        if (
            this.hasFieldValidationDetails(
                error.details,
            )
        ) {
            return null;
        }

        return error.message;
    }

    protected onSearchChange(
        value: string,
    ): void {
        this.searchTerm = value;
        this.search$.next(value);
    }

    protected clearSearch(): void {
        this.searchTerm = '';
        this.search$.next('');
    }

    protected onStatusChange(
        status: TeamLifecycleStatus,
    ): void {
        this.store.dispatch(
            TeamListActions
                .changeStatus({
                    status,
                }),
        );
    }

    protected onPageSizeChange(
        value: number,
    ): void {
        if (
            value !== 20
            && value !== 50
            && value !== 100
        ) {
            return;
        }

        this.store.dispatch(
            TeamListActions
                .changePageSize({
                    pageSize:
                        value as TeamPageSize,
                }),
        );
    }

    protected onSortFieldChange(
        sortBy: TeamSortField,
    ): void {
        this.store.dispatch(
            TeamListActions
                .changeSort({
                    sortBy,
                    sortDir:
                        this.filter().sortDir,
                }),
        );
    }

    protected onSortDirectionChange(
        sortDir: TeamSortDirection,
    ): void {
        this.store.dispatch(
            TeamListActions
                .changeSort({
                    sortBy:
                        this.filter().sortBy,
                    sortDir,
                }),
        );
    }

    protected previousPage(): void {
        const pagination =
            this.pagination();

        if (
            pagination === null
            || !pagination.hasPrevious
            || this.status() === 'loading'
        ) {
            return;
        }

        this.store.dispatch(
            TeamListActions
                .changePage({
                    page:
                        pagination.page - 1,
                }),
        );
    }

    protected nextPage(): void {
        const pagination =
            this.pagination();

        if (
            pagination === null
            || !pagination.hasNext
            || this.status() === 'loading'
        ) {
            return;
        }

        this.store.dispatch(
            TeamListActions
                .changePage({
                    page:
                        pagination.page + 1,
                }),
        );
    }

    protected refresh(): void {
        this.store.dispatch(
            TeamListActions.refresh(),
        );
    }

    private clearServerErrors(): void {
        const controls = [
            this.createForm.controls
                .displayName,
            this.createForm.controls.name,
            this.createForm.controls
                .description,
        ];

        for (const control of controls) {
            const errors =
                control.errors;

            if (
                !errors
                || !('server' in errors)
            ) {
                continue;
            }

            const {
                server: _server,
                ...remainingErrors
            } = errors;

            control.setErrors(
                Object.keys(
                    remainingErrors,
                ).length > 0
                    ? remainingErrors
                    : null,
            );
        }
    }

    private applyServerFieldErrors(
        code: string,
        message: string,
        details?: unknown[],
    ): void {
        this.clearServerErrors();

        switch (code) {
            case 'INVALID_TEAM_NAME':
                this.setServerError(
                    'displayName',
                    message,
                );
                break;

            case 'INVALID_TEAM_SLUG':
            case 'TEAM_SLUG_ALREADY_EXISTS':
                this.setServerError(
                    'name',
                    message,
                );
                break;

            case 'INVALID_TEAM_DESCRIPTION':
                this.setServerError(
                    'description',
                    message,
                );
                break;
        }

        if (!Array.isArray(details)) {
            return;
        }

        for (const detail of details) {
            if (
                !detail
                || typeof detail
                    !== 'object'
            ) {
                continue;
            }

            const candidate =
                detail as
                    ValidationErrorDetail;

            if (
                typeof candidate.field
                    !== 'string'
                || typeof candidate.message
                    !== 'string'
            ) {
                continue;
            }

            if (
                candidate.field
                    === 'displayName'
                || candidate.field
                    === 'name'
                || candidate.field
                    === 'description'
            ) {
                this.setServerError(
                    candidate.field,
                    candidate.message,
                );
            }
        }
    }

    private setServerError(
        field:
            | 'displayName'
            | 'name'
            | 'description',
        message: string,
    ): void {
        const control =
            this.createForm.controls[field];

        control.setErrors({
            ...(control.errors ?? {}),
            server: message,
        });

        control.markAsTouched();
    }

    private errorCodeTargetsField(
        code: string,
    ): boolean {
        return (
            code
                === 'INVALID_TEAM_NAME'
            || code
                === 'INVALID_TEAM_SLUG'
            || code
                === 'INVALID_TEAM_DESCRIPTION'
            || code
                === 'TEAM_SLUG_ALREADY_EXISTS'
        );
    }

    private hasFieldValidationDetails(
        details?: unknown[],
    ): boolean {
        if (!Array.isArray(details)) {
            return false;
        }

        return details.some(detail => {
            if (
                !detail
                || typeof detail
                    !== 'object'
            ) {
                return false;
            }

            const field =
                (
                    detail as
                        ValidationErrorDetail
                ).field;

            return (
                field === 'displayName'
                || field === 'name'
                || field === 'description'
            );
        });
    }
}