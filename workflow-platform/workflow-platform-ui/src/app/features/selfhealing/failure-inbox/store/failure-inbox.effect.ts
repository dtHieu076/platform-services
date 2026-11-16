import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, map, switchMap, withLatestFrom } from 'rxjs/operators';

import { normalizeApiError } from '../../../../core/http/http-error.util';
import { FailureService } from '../../services/failure.service';
import { FailureInboxActions } from './failure-inbox.action';
import { selectFailureInboxState } from './failure-inbox.reducer';
import type { FailureInboxState } from '../types/failure-inbox.state';

@Injectable()
export class FailureInboxEffects {
  private readonly actions$ = inject(Actions);
  private readonly store = inject(Store<{ failureInbox: FailureInboxState }>);
  private readonly api = inject(FailureService);

  readonly loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(FailureInboxActions.loadList),
      withLatestFrom(this.store.select(selectFailureInboxState)),
      switchMap(([{ filter }, state]) => {
        const merged = { ...state.filter, ...(filter ?? {}) };
        return this.api.list(merged).pipe(
          map((res) =>
            FailureInboxActions.loadListSuccess({
              items: res.data ?? [],
              pagination: res.pagination ?? null,
            }),
          ),
          catchError((err) => of(FailureInboxActions.loadListFailure({ error: normalizeApiError(err) }))),
        );
      }),
    ),
  );
  readonly loadRoiSummary$ = createEffect(() =>
    this.actions$.pipe(
      ofType(FailureInboxActions.loadRoiSummary, FailureInboxActions.refresh),
      switchMap(() => {
        const to = new Date().toISOString();
        const from = new Date(Date.now() - 30 * 24 * 3600 * 1000).toISOString();
        return this.api.getRoiSummary({ from, to }).pipe(
          map((res) => FailureInboxActions.loadRoiSummarySuccess({ roi: res.data! })),
          catchError((err) => of(FailureInboxActions.loadRoiSummaryFailure({ error: normalizeApiError(err) }))),
        );
      }),
    ),
  );
  readonly loadSummary$ = createEffect(() =>
    this.actions$.pipe(
      ofType(FailureInboxActions.loadSummary),
      switchMap(() =>
        this.api.getSummary().pipe(
          map((res) => {
            const summary = res.data;
            if (!summary) {
              return FailureInboxActions.loadSummaryFailure({
                error: { code: 'EMPTY', message: 'Summary response empty' },
              });
            }
            return FailureInboxActions.loadSummarySuccess({ summary });
          }),
          catchError((err) => of(FailureInboxActions.loadSummaryFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly reloadOnFilterChange$ = createEffect(() =>
    this.actions$.pipe(
      ofType(FailureInboxActions.changeFilter, FailureInboxActions.refresh),
      map(() => FailureInboxActions.loadList({})),
    ),
  );

  readonly reloadSummaryOnRefresh$ = createEffect(() =>
    this.actions$.pipe(
      ofType(FailureInboxActions.refresh),
      map(() => FailureInboxActions.loadSummary()),
    ),
  );
}
