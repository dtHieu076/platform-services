import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, map, mergeMap, switchMap, withLatestFrom } from 'rxjs/operators';
import { IncidentListActions } from './incident-list.action';
import { IncidentService, BackgroundJobService } from '../../../../core/api';
import { IncidentListState } from '../types/incident-list.state';

@Injectable()
export class IncidentListEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(IncidentService);
  private readonly bgJobApi = inject(BackgroundJobService);
  private readonly store = inject(Store);

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentListActions.loadList),
      switchMap(({ filter }) =>
        this.api.incidentList(
          'dev',
          filter.page ?? 1,
          filter.pageSize ?? 20,
          filter.status ?? 'open',
          filter.processDefinitionId,
          filter.topicId,
          filter.incidentType,
          filter.createdAfter,
          filter.createdBefore,
          filter.sortBy ?? 'createdAt',
          filter.sortDir ?? 'desc',
        ).pipe(
          map((response) => IncidentListActions.loadListSuccess({ response })),
          catchError((error) => of(IncidentListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );

  refresh$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentListActions.refresh),
      withLatestFrom(this.store.select((s: any) => s.incidentList as IncidentListState)),
      switchMap(([_, state]) =>
        this.api.incidentList(
          'dev',
          state.filter.page ?? 1,
          state.filter.pageSize ?? 20,
          state.filter.status ?? 'open',
          state.filter.processDefinitionId,
          state.filter.topicId,
          state.filter.incidentType,
          state.filter.createdAfter,
          state.filter.createdBefore,
          state.filter.sortBy ?? 'createdAt',
          state.filter.sortDir ?? 'desc',
        ).pipe(
          map((response) => IncidentListActions.loadListSuccess({ response })),
          catchError((error) => of(IncidentListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );

  quickRetry$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentListActions.quickRetry),
      mergeMap(({ id, note }) =>
        this.api.incidentRetry('dev', id, { note }).pipe(
          map(() => IncidentListActions.quickRetrySuccess({ id })),
          catchError((error) => of(IncidentListActions.quickRetryFailure({ id, error }))),
        ),
      ),
    ),
  );

  quickResolve$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentListActions.quickResolve),
      mergeMap(({ id, resolutionNote }) =>
        this.api.incidentResolve('dev', id, { resolutionNote }).pipe(
          map((r) => IncidentListActions.quickResolveSuccess({ id, response: r.data! })),
          catchError((error) => of(IncidentListActions.quickResolveFailure({ id, error }))),
        ),
      ),
    ),
  );

  bulkRetry$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentListActions.bulkRetry),
      switchMap(({ filter, note }) =>
        this.api.incidentBulkRetry('dev', { filters: filter as any, note }).pipe(
          map((r) => IncidentListActions.bulkRetrySuccess({ result: r.data })),
          catchError((error) => of(IncidentListActions.bulkRetryFailure({ error }))),
        ),
      ),
    ),
  );

  // Poll background job (US-023 scenario 2) — component sẽ dispatch định kỳ
  pollBackgroundJob$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentListActions.pollBackgroundJob),
      switchMap(({ jobId }) =>
        this.bgJobApi.backgroundJobGetById(jobId).pipe(
          map((r) => IncidentListActions.pollBackgroundJobSuccess({ response: r.data! })),
          catchError((error) => of(IncidentListActions.pollBackgroundJobFailure({ error }))),
        ),
      ),
    ),
  );

  // TODO backend: GET /api/v1/incidents/stats — API chưa tồn tại
  loadStats$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentListActions.loadStats),
      switchMap(() =>
        of(
          IncidentListActions.loadStatsFailure({
            error: new Error('API GET /incidents/stats chưa được backend triển khai'),
          }),
        ),
      ),
    ),
  );

  // Auto refresh sau khi retry/resolve/bulk retry sync thành công
  autoRefresh$ = createEffect(() =>
    this.actions$.pipe(
      ofType(
        IncidentListActions.quickRetrySuccess,
        IncidentListActions.quickResolveSuccess,
      ),
      map(() => IncidentListActions.refresh()),
    ),
  );
}