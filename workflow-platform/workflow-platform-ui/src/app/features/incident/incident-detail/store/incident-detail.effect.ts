import { normalizeApiError } from '../../../../core/http/http-error.util';
﻿import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, filter, map, switchMap, withLatestFrom } from 'rxjs/operators';
import { IncidentDetailActions } from './incident-detail.action';
import { IncidentService } from '../../services/incident.service';
import { IncidentDetailState } from '../types/incident-detail.state';

@Injectable()
export class IncidentDetailEffects {
  private readonly actions$ = inject(Actions);
  private readonly incidents = inject(IncidentService);
  private readonly store = inject(Store);

  loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentDetailActions.loadDetail),
      switchMap(({ id }) =>
        this.incidents.getById(id).pipe(
          map((r) => IncidentDetailActions.loadDetailSuccess({ response: r.data! })),
          catchError((error) => of(IncidentDetailActions.loadDetailFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  refreshDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentDetailActions.refreshDetail),
      withLatestFrom(this.store.select((s: any) => s.incidentDetail as IncidentDetailState)),
      filter(([_, state]) => !!state.lastLoadId),
      switchMap(([_, state]) =>
        this.incidents.getById(state.lastLoadId!).pipe(
          map((r) => IncidentDetailActions.loadDetailSuccess({ response: r.data! })),
          catchError((error) => of(IncidentDetailActions.loadDetailFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  retry$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentDetailActions.retry),
      switchMap(({ id, note }) =>
        this.incidents.retry(id, { note }).pipe(
          map((r) => IncidentDetailActions.retrySuccess({ response: r.data })),
          catchError((error) => of(IncidentDetailActions.retryFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  resolve$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentDetailActions.resolve),
      switchMap(({ id, resolutionNote }) =>
        this.incidents.resolve(id, { resolutionNote }).pipe(
          map((r) => IncidentDetailActions.resolveSuccess({ response: r.data! })),
          catchError((error) => of(IncidentDetailActions.resolveFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  // Integrate with the actual add comment API
  addComment$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentDetailActions.addComment),
      switchMap(({ id, content }) =>
        this.incidents.addComment(id, content).pipe(
          map((r) => IncidentDetailActions.addCommentSuccess({ response: r.data! })),
          catchError((error) => of(IncidentDetailActions.addCommentFailure({ error:normalizeApiError(error)}))),
        )
      ),
    ),
  );

  // Integrate with the actual delete comment API
  deleteComment$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentDetailActions.deleteComment),
      switchMap(({ incidentId, commentId }) =>
        this.incidents.deleteComment(incidentId, commentId).pipe(
          map(() => IncidentDetailActions.deleteCommentSuccess({ commentId })),
          catchError((error) => of(IncidentDetailActions.deleteCommentFailure({ error:normalizeApiError(error)}))),
        )
      ),
    ),
  );

  autoRefresh$ = createEffect(() =>
    this.actions$.pipe(
      ofType(
        IncidentDetailActions.retrySuccess,
        IncidentDetailActions.resolveSuccess,
        IncidentDetailActions.addCommentSuccess,
        IncidentDetailActions.deleteCommentSuccess,
      ),
      map(() => IncidentDetailActions.refreshDetail()),
    ),
  );
}
