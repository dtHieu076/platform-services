import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { IncidentDetailActions } from './incident-detail.action';
import { IncidentService } from '../../../../core/api';

@Injectable()
export class IncidentDetailEffects {
  constructor(
    private actions$: Actions,
    private incidentService: IncidentService,
  ) {}

  loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentDetailActions.loadDetail),
      switchMap(({ id }) =>
        this.incidentService.getById5('dev').pipe(
          map((response) => IncidentDetailActions.loadDetailSuccess({ response: response.data! })),
          catchError((error) => of(IncidentDetailActions.loadDetailFailure({ error }))),
        ),
      ),
    ),
  );

  retry$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentDetailActions.retry),
      switchMap(({ id, note }) =>
        this.incidentService.retry('dev', { note }).pipe(
          map((response) => IncidentDetailActions.retrySuccess({ response: response.data! })),
          catchError((error) => of(IncidentDetailActions.retryFailure({ error }))),
        ),
      ),
    ),
  );

  resolve$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentDetailActions.resolve),
      switchMap(({ id, resolutionNote }) =>
        this.incidentService.resolve('dev', { resolutionNote }).pipe(
          map((response) => IncidentDetailActions.resolveSuccess({ response: response.data! })),
          catchError((error) => of(IncidentDetailActions.resolveFailure({ error }))),
        ),
      ),
    ),
  );

  bulkRetry$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentDetailActions.bulkRetry),
      switchMap(({ filter, note }) =>
        this.incidentService.bulkRetry('dev', { filters: filter, note }).pipe(
          map((response) => IncidentDetailActions.bulkRetrySuccess({ response: response.data! })),
          catchError((error) => of(IncidentDetailActions.bulkRetryFailure({ error }))),
        ),
      ),
    ),
  );
}
