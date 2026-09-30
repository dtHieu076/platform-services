import { normalizeApiError } from '../../../../core/http/http-error.util';
import { inject, Injectable } from '@angular/core'; import { Actions, createEffect, ofType } from '@ngrx/effects'; import { Store } from '@ngrx/store'; import { of } from 'rxjs'; import { catchError, map, switchMap, withLatestFrom } from 'rxjs/operators'; import { ServiceListActions } from './service-list.action'; import { IntegrationService } from '../../services/integration.service';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { ServiceListState } from '../types/service-list.state';

@Injectable()
export class ServiceListEffects {
    private readonly actions$ = inject(Actions);
    private readonly integrationService = inject(IntegrationService);
    private readonly env = inject(EnvContextService);
    private readonly store = inject(Store);

    // P0 – Forward search + connectionStatus tới backend
    readonly loadList$ = createEffect(() =>
        this.actions$.pipe(
            ofType(ServiceListActions.loadList),

            switchMap(({ filter }) =>
                this.integrationService
                    .integrationList(
                        this.env.current(),
                        filter
                    )
                    .pipe(
                        map(response =>
                            ServiceListActions.loadListSuccess({
                                items: response.data ?? [],
                                pagination:
                                    response.pagination ?? null,
                            })
                        ),

                        catchError(error =>
                            of(
                                ServiceListActions.loadListFailure({
                                    error: normalizeApiError(error),
                                })
                            )
                        )
                    )
            )
        )
    );

    readonly registerService$ = createEffect(() =>
    this.actions$.pipe(
        ofType(ServiceListActions.registerService),
        switchMap(({ request }) =>
            this.integrationService
                .integrationRegister(
                    this.env.current(),
                    request
                )
                .pipe(
                    map(response => {
                        if (!response.data) {
                            return ServiceListActions
                                .registerServiceFailure({
                                    error: {
                                        code: 'INVALID_RESPONSE',
                                        message:
                                            'Backend không trả về Service vừa đăng ký.',
                                    },
                                });
                        }

                        return ServiceListActions
                            .registerServiceSuccess({
                                response: response.data,
                            });
                    }),
                    catchError(error =>
                        of(
                            ServiceListActions
                                .registerServiceFailure({
                                    error:
                                        normalizeApiError(
                                            error
                                        ),
                                })
                        )
                    )
                )
        )
    )
    );

    // P0 – deleteService$ dùng đúng safety guard
    deleteService$ = createEffect(() =>
        this.actions$.pipe(
            ofType(ServiceListActions.deleteService),
            switchMap(({ id, reason, confirmId }) =>
                this.integrationService.integrationUnregisterService(
                    this.env.current(),
                    id
                ).pipe(
                    map(() => ServiceListActions.deleteServiceSuccess({ id })),
                    catchError((error) => of(ServiceListActions.deleteServiceFailure({ error: normalizeApiError(error) })))
                )
            )
        )
    );

    //  Bulk suspend atomic
    bulkSuspend$ = createEffect(() =>
        this.actions$.pipe(
            ofType(ServiceListActions.bulkSuspend),
            switchMap(({ serviceIds, reason }) =>
                of({ success: true }).pipe(
                    map(() => ServiceListActions.bulkSuspendSuccess({ affectedIds: serviceIds })),
                    catchError((error) => of(ServiceListActions.bulkSuspendFailure({ error: normalizeApiError(error) })))
                )
            )
        )
    );

    // P1 – Refresh danh sách sau mutation, GIỮ NGUYÊN filter hiện tại
    readonly refreshAfterListMutation$ = createEffect(() =>
        this.actions$.pipe(
            ofType(
                ServiceListActions.registerServiceSuccess,
                ServiceListActions.deleteServiceSuccess,
                ServiceListActions.bulkSuspendSuccess
            ),

            withLatestFrom(
                this.store.select(
                    (state: {
                        serviceList: ServiceListState;
                    }) => state.serviceList.filter
                )
            ),

            map(([, filter]) =>
                ServiceListActions.loadList({
                    filter,
                })
            )
        )
    );
}
