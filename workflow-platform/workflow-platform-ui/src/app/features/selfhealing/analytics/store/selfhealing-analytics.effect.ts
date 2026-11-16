import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { forkJoin, of } from 'rxjs';
import { catchError, map, switchMap, withLatestFrom } from 'rxjs/operators';
import { PerformanceInsightService } from '../../services/performance-insight.service';
import { normalizeApiError } from '../../../../core/http/http-error.util';
import { SelfhealingAnalyticsService } from '../../services/analytics.service';
import { SelfhealingAnalyticsActions } from './selfhealing-analytics.action';
import { selectSelfhealingAnalyticsState } from './selfhealing-analytics.reducer';
import type { SelfhealingAnalyticsState } from '../types/selfhealing-analytics.state';

@Injectable()
export class SelfhealingAnalyticsEffects {
  private readonly actions$ = inject(Actions);
  private readonly store = inject(Store<{ selfhealingAnalytics: SelfhealingAnalyticsState }>);
  private readonly api = inject(SelfhealingAnalyticsService);
  private readonly perfApi = inject(PerformanceInsightService);

  private loadDashboard(state: SelfhealingAnalyticsState) {
    const { range, granularity } = state;

    const overview$ = this.api.getOverview(range).pipe(
      map((res) =>
        res.data
          ? SelfhealingAnalyticsActions.loadOverviewSuccess({ overview: res.data })
          : SelfhealingAnalyticsActions.loadOverviewFailure({ error: normalizeApiError(new Error('Empty')) }),
      ),
      catchError((err) => of(SelfhealingAnalyticsActions.loadOverviewFailure({ error: normalizeApiError(err) }))),
    );

    const mttr$ = this.api.getMttrTrend(range, granularity).pipe(
      map((res) => SelfhealingAnalyticsActions.loadMttrSuccess({ points: res.data ?? [] })),
      catchError((err) => of(SelfhealingAnalyticsActions.loadMttrFailure({ error: normalizeApiError(err) }))),
    );

    const autoFix$ = this.api.getAutoFixRate(range, granularity).pipe(
      map((res) => SelfhealingAnalyticsActions.loadAutoFixSuccess({ points: res.data ?? [] })),
      catchError((err) => of(SelfhealingAnalyticsActions.loadAutoFixFailure({ error: normalizeApiError(err) }))),
    );

    const llm$ = this.api.getLlmUsage(range, granularity).pipe(
      map((res) => SelfhealingAnalyticsActions.loadLlmUsageSuccess({ points: res.data ?? [] })),
      catchError((err) => of(SelfhealingAnalyticsActions.loadLlmUsageFailure({ error: normalizeApiError(err) }))),
    );

    const wrong$ = this.api.getWrongActions(range).pipe(
      map((res) => SelfhealingAnalyticsActions.loadWrongActionsSuccess({ items: res.data ?? [] })),
      catchError((err) => of(SelfhealingAnalyticsActions.loadWrongActionsFailure({ error: normalizeApiError(err) }))),
    );

    const silent$ = this.api.getSilentErrors(range).pipe(
      map((res) => SelfhealingAnalyticsActions.loadSilentErrorsSuccess({ points: res.data ?? [] })),
      catchError((err) => of(SelfhealingAnalyticsActions.loadSilentErrorsFailure({ error: normalizeApiError(err) }))),
    );

    return forkJoin([overview$, mttr$, autoFix$, llm$, wrong$, silent$]).pipe(switchMap((actions) => actions));
  }
  readonly loadRoi$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SelfhealingAnalyticsActions.loadRoi),
      withLatestFrom(this.store.select(selectSelfhealingAnalyticsState)),
      switchMap(([, state]) =>
        this.api.getRoi(state.range).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty');
            return SelfhealingAnalyticsActions.loadRoiSuccess({ roi: res.data });
          }),
          catchError((err) => of(SelfhealingAnalyticsActions.loadRoiFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly loadDashboard$ = createEffect(() =>
    this.actions$.pipe(
      ofType(
        SelfhealingAnalyticsActions.loadDashboard,
        SelfhealingAnalyticsActions.setPreset,
        SelfhealingAnalyticsActions.setRange,
        SelfhealingAnalyticsActions.setGranularity,
        SelfhealingAnalyticsActions.refresh,
      ),
      withLatestFrom(this.store.select(selectSelfhealingAnalyticsState)),
      switchMap(([, state]) => this.loadDashboard(state)),
    ),
  );

  readonly loaEvaluation$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SelfhealingAnalyticsActions.loadEvaluation),
      switchMap(() =>
        this.perfApi.getEvaluation().pipe(
          map((report) => SelfhealingAnalyticsActions.loadEvaluationSuccess({ report })),
          catchError((err) => of(SelfhealingAnalyticsActions.loadEvaluationFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );
}
