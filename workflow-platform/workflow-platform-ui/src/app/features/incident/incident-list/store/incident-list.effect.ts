import { normalizeApiError } from '../../../../core/http/http-error.util';
import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, map, mergeMap, switchMap, withLatestFrom } from 'rxjs/operators';
import { BackgroundJobService } from '../../../background-job/public-api';
import { IncidentService } from '../../services/incident.service';
import { IncidentListActions } from './incident-list.action';
import { IncidentListState } from '../types/incident-list.state';

@Injectable()
export class IncidentListEffects {
    private readonly actions$ = inject(Actions);
    private readonly incidents = inject(IncidentService);
    private readonly jobs = inject(BackgroundJobService);
    private readonly store = inject(Store);

    loadList$ = createEffect(() =>
        this.actions$.pipe(
            ofType(IncidentListActions.loadList),
            switchMap(({ filter }) =>
                this.incidents.list(filter).pipe(
                    map((response) => IncidentListActions.loadListSuccess({
                items: response.data ?? [],
                pagination: response.pagination ?? null,
              })),
                    catchError((error) => of(IncidentListActions.loadListFailure({ error:normalizeApiError(error)})))
                )
            )
        )
    );

    refresh$ = createEffect(() =>
        this.actions$.pipe(
            ofType(IncidentListActions.refresh),
            withLatestFrom(this.store.select((s: any) => s.incidentList as IncidentListState)),
            switchMap(([_, s]) =>
                this.incidents.list(s.filter).pipe(
                    map((response) => IncidentListActions.loadListSuccess({
                items: response.data ?? [],
                pagination: response.pagination ?? null,
              })),
                    catchError((error) => of(IncidentListActions.loadListFailure({ error:normalizeApiError(error)})))
                )
            )
        )
    );

    quickRetry$ = createEffect(() =>
        this.actions$.pipe(
            ofType(IncidentListActions.quickRetry),
            mergeMap(({ id, note }) =>
                this.incidents.retry(id, { note }).pipe(
                    map(() => IncidentListActions.quickRetrySuccess({ id })),
                    catchError((error) => of(IncidentListActions.quickRetryFailure({ id, error:normalizeApiError(error)})))
                )
            )
        )
    );

    quickResolve$ = createEffect(() =>
        this.actions$.pipe(
            ofType(IncidentListActions.quickResolve),
            mergeMap(({ id, resolutionNote }) =>
                this.incidents.resolve(id, { resolutionNote }).pipe(
                    map((r) => IncidentListActions.quickResolveSuccess({ id, response: r.data! })),
                    catchError((error) => of(IncidentListActions.quickResolveFailure({ id, error:normalizeApiError(error)})))
                )
            )
        )
    );

    bulkRetry$ = createEffect(() =>
        this.actions$.pipe(
            ofType(IncidentListActions.bulkRetry),
            switchMap(({ filter, note }) =>
                this.incidents
                    .bulkRetry({
                        filters: {
                            processDefinitionId: filter.processDefinitionId,
                            topicId: filter.topicId,
                            incidentType: filter.incidentType,
                            createdAfter: filter.createdAfter,
                            createdBefore: filter.createdBefore,
                        },
                        note,
                    })
                    .pipe(
                        map((r) => IncidentListActions.bulkRetrySuccess({ result: r.data })),
                        catchError((error) => of(IncidentListActions.bulkRetryFailure({ error:normalizeApiError(error)})))
                    )
            )
        )
    );

    pollBackgroundJob$ = createEffect(() =>
        this.actions$.pipe(
            ofType(IncidentListActions.pollBackgroundJob),
            switchMap(({ jobId }) =>
                this.jobs.getById(jobId).pipe(
                    map((r) => IncidentListActions.pollBackgroundJobSuccess({ response: r.data! })),
                    catchError((error) => of(IncidentListActions.pollBackgroundJobFailure({ error:normalizeApiError(error)})))
                )
            )
        )
    );

    loadStats$ = createEffect(() =>
        this.actions$.pipe(
            ofType(IncidentListActions.loadStats),
            switchMap(() =>
                of(
                    IncidentListActions.loadStatsFailure({
                        error: normalizeApiError(new Error('API GET /incidents/stats chưa được backend triển khai')),
                    })
                )
            )
        )
    );

    autoRefresh$ = createEffect(() =>
        this.actions$.pipe(
            ofType(IncidentListActions.quickRetrySuccess, IncidentListActions.quickResolveSuccess),
            map(() => IncidentListActions.refresh())
        )
    );
}
