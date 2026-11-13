import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, map, switchMap, withLatestFrom } from 'rxjs/operators';

import { normalizeApiError } from '../../../../core/http/http-error.util';
import { PerformanceInsightService } from '../../services/performance-insight.service';
import { PerformanceInsightActions } from './performance-insight.action';
import { selectPerformanceInsightState } from './performance-insight.reducer';
import type { PerformanceInsightState } from '../types/performance-insight.state';

@Injectable()
export class PerformanceInsightEffects {
  private readonly actions$ = inject(Actions);
  private readonly store = inject(Store<{ performanceInsight: PerformanceInsightState }>);
  private readonly api = inject(PerformanceInsightService);

  readonly loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(PerformanceInsightActions.loadList),
      withLatestFrom(this.store.select(selectPerformanceInsightState)),
      switchMap(([{ filter }, state]) => {
        const merged = { ...state.filter, ...(filter ?? {}) };
        return this.api
          .list({
            status: merged.status,
            elementId: merged.elementId,
            diagnosisType: merged.diagnosisType,
            from: merged.from,
            to: merged.to,
            page: merged.page,
            pageSize: merged.pageSize,
          })
          .pipe(
            map(({ items, pagination }) =>
              PerformanceInsightActions.loadListSuccess({ items, pagination: pagination ?? null }),
            ),
            catchError((err) => of(PerformanceInsightActions.loadListFailure({ error: normalizeApiError(err) }))),
          );
      }),
    ),
  );

  readonly reloadOnFilterChange$ = createEffect(() =>
    this.actions$.pipe(
      ofType(PerformanceInsightActions.changeFilter, PerformanceInsightActions.refresh),
      map(() => PerformanceInsightActions.loadList({})),
    ),
  );

  readonly loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(PerformanceInsightActions.loadDetail),
      switchMap(({ id }) =>
        this.api.get(id).pipe(
          map((detail) => PerformanceInsightActions.loadDetailSuccess({ detail })),
          catchError((err) => of(PerformanceInsightActions.loadDetailFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly submitFeedback$ = createEffect(() =>
    this.actions$.pipe(
      ofType(PerformanceInsightActions.submitFeedback),
      switchMap(({ id, feedback }) =>
        this.api.submitFeedback(id, feedback).pipe(
          map(() => PerformanceInsightActions.submitFeedbackSuccess({ id, feedback })),
          catchError((err) => of(PerformanceInsightActions.submitFeedbackFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly reloadAfterFeedback$ = createEffect(() =>
    this.actions$.pipe(
      ofType(PerformanceInsightActions.submitFeedbackSuccess),
      map(() => PerformanceInsightActions.refresh()),
    ),
  );

  readonly loadHealth$ = createEffect(() =>
    this.actions$.pipe(
      ofType(PerformanceInsightActions.loadHealth, PerformanceInsightActions.refresh),
      switchMap(() =>
        this.api.getHealth().pipe(
          map((health) => PerformanceInsightActions.loadHealthSuccess({ health })),
          catchError((err) => of(PerformanceInsightActions.loadHealthFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly loadWatchlist$ = createEffect(() =>
    this.actions$.pipe(
      ofType(PerformanceInsightActions.loadWatchlist, PerformanceInsightActions.refresh),
      switchMap(() =>
        this.api.getWatchlist().pipe(
          map((res) => PerformanceInsightActions.loadWatchlistSuccess({ elements: [...res.elements] })),
          catchError((err) => of(PerformanceInsightActions.loadWatchlistFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly loadAlertConfig$ = createEffect(() =>
    this.actions$.pipe(
      ofType(PerformanceInsightActions.loadAlertConfig),
      switchMap(() =>
        this.api.getAlertConfig().pipe(
          map((config) => PerformanceInsightActions.loadAlertConfigSuccess({ config })),
          catchError((err) => of(PerformanceInsightActions.loadAlertConfigFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly saveAlertConfig$ = createEffect(() =>
    this.actions$.pipe(
      ofType(PerformanceInsightActions.saveAlertConfig),
      switchMap(({ config }) =>
        this.api.updateAlertConfig(config).pipe(
          map((updated) => PerformanceInsightActions.saveAlertConfigSuccess({ config: updated })),
          catchError((err) => of(PerformanceInsightActions.saveAlertConfigFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );
}
