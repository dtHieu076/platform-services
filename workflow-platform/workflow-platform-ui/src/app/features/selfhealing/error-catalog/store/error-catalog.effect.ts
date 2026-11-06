import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, map, switchMap, withLatestFrom } from 'rxjs/operators';

import { normalizeApiError } from '../../../../core/http/http-error.util';
import { ErrorCatalogService } from '../../services/error-catalog.service';
import { ErrorCatalogActions } from './error-catalog.action';
import { selectErrorCatalogState } from './error-catalog.reducer';
import type { ErrorCatalogState } from '../types/error-catalog.state';

@Injectable()
export class ErrorCatalogEffects {
  private readonly actions$ = inject(Actions);
  private readonly store = inject(Store<{ errorCatalog: ErrorCatalogState }>);
  private readonly api = inject(ErrorCatalogService);

  readonly loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ErrorCatalogActions.loadList),
      withLatestFrom(this.store.select(selectErrorCatalogState)),
      switchMap(([{ filter }, state]) => {
        const merged = { ...state.filter, ...(filter ?? {}) };
        return this.api.list(merged).pipe(
          map((res) =>
            ErrorCatalogActions.loadListSuccess({
              items: res.data ?? [],
              pagination: res.pagination ?? null,
            }),
          ),
          catchError((err) => of(ErrorCatalogActions.loadListFailure({ error: normalizeApiError(err) }))),
        );
      }),
    ),
  );

  readonly reloadOnFilterChange$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ErrorCatalogActions.changeFilter),
      map(() => ErrorCatalogActions.loadList({})),
    ),
  );

  readonly loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ErrorCatalogActions.loadDetail),
      switchMap(({ id }) =>
        this.api.getById(id).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return ErrorCatalogActions.loadDetailSuccess({ entry: res.data });
          }),
          catchError((err) => of(ErrorCatalogActions.loadDetailFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly submitForm$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ErrorCatalogActions.submitForm),
      switchMap(({ mode, id, payload }) => {
        const call$ = mode === 'create' ? this.api.create(payload) : this.api.update(id!, payload);
        return call$.pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return ErrorCatalogActions.submitFormSuccess({ entry: res.data, mode });
          }),
          catchError((err) => of(ErrorCatalogActions.submitFormFailure({ error: normalizeApiError(err) }))),
        );
      }),
    ),
  );

  readonly deleteEntry$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ErrorCatalogActions.deleteEntry),
      switchMap(({ id }) =>
        this.api.delete(id).pipe(
          map(() => ErrorCatalogActions.deleteEntrySuccess({ id })),
          catchError((err) => of(ErrorCatalogActions.deleteEntryFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly loadSuggestions$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ErrorCatalogActions.loadSuggestions),
      switchMap(() =>
        this.api.listSuggestions().pipe(
          map((res) => ErrorCatalogActions.loadSuggestionsSuccess({ items: res.data ?? [] })),
          catchError((err) => of(ErrorCatalogActions.loadSuggestionsFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly approveSuggestion$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ErrorCatalogActions.approveSuggestion),
      switchMap(({ id }) =>
        this.api.approveSuggestion(id).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return ErrorCatalogActions.approveSuggestionSuccess({ id, entry: res.data });
          }),
          catchError((err) => of(ErrorCatalogActions.approveSuggestionFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly rejectSuggestion$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ErrorCatalogActions.rejectSuggestion),
      switchMap(({ id, reason }) =>
        this.api.rejectSuggestion(id, reason).pipe(
          map(() => ErrorCatalogActions.rejectSuggestionSuccess({ id })),
          catchError((err) => of(ErrorCatalogActions.rejectSuggestionFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly runMatchTest$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ErrorCatalogActions.runMatchTest),
      switchMap(({ entryId, failureId }) =>
        this.api.testMatch({ entryId, failureId }).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return ErrorCatalogActions.runMatchTestSuccess({ result: res.data });
          }),
          catchError((err) => of(ErrorCatalogActions.runMatchTestFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );
}
