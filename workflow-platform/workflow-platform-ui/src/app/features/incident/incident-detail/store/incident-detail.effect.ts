import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store, Action } from '@ngrx/store';
import { of, Observable } from 'rxjs';
import { catchError, filter, map, switchMap, withLatestFrom } from 'rxjs/operators';
import { IncidentDetailActions } from './incident-detail.action';
import { IncidentService } from '../../../../core/api';
import { IncidentDetailState } from '../types/incident-detail.state';

@Injectable()
export class IncidentDetailEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(IncidentService);
  private readonly store = inject(Store);

  loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentDetailActions.loadDetail),
      switchMap(({ id }) =>
        this.api.incidentGetById('dev', id).pipe(
          map((r) => IncidentDetailActions.loadDetailSuccess({ response: r.data! })),
          catchError((error) => of(IncidentDetailActions.loadDetailFailure({ error }))),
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
        this.api.incidentGetById('dev', state.lastLoadId!).pipe(
          map((r) => IncidentDetailActions.loadDetailSuccess({ response: r.data! })),
          catchError((error) => of(IncidentDetailActions.loadDetailFailure({ error }))),
        ),
      ),
    ),
  );

  retry$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentDetailActions.retry),
      switchMap(({ id, note }) =>
        this.api.incidentRetry('dev', id, { note }).pipe(
          map((r) => IncidentDetailActions.retrySuccess({ response: r.data })),
          catchError((error) => of(IncidentDetailActions.retryFailure({ error }))),
        ),
      ),
    ),
  );

  resolve$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentDetailActions.resolve),
      switchMap(({ id, resolutionNote }) =>
        this.api.incidentResolve('dev', id, { resolutionNote }).pipe(
          map((r) => IncidentDetailActions.resolveSuccess({ response: r.data! })),
          catchError((error) => of(IncidentDetailActions.resolveFailure({ error }))),
        ),
      ),
    ),
  );

  // Integrate with the actual add comment API
  addComment$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentDetailActions.addComment),
      switchMap(({ id, content }) =>
        ((this.api as any).incidentAddComment('dev', id, { content }) as Observable<any>).pipe(
          map((r: any) => IncidentDetailActions.addCommentSuccess({ response: r.data! })),
          catchError((error) => of(IncidentDetailActions.addCommentFailure({ error }))),
        ) as Observable<Action>
      ),
    ),
  );

  // Integrate with the actual delete comment API
  deleteComment$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentDetailActions.deleteComment),
      switchMap(({ incidentId, commentId }) =>
        ((this.api as any).incidentDeleteComment('dev', incidentId, commentId) as Observable<any>).pipe(
          map(() => IncidentDetailActions.deleteCommentSuccess({ commentId })),
          catchError((error) => of(IncidentDetailActions.deleteCommentFailure({ error }))),
        ) as Observable<Action>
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