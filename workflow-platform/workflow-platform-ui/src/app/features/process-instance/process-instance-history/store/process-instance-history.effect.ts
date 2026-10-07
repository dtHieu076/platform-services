// features/process-instance/process-instance-history/store/process-instance-history.effect.ts

import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Action, Store } from '@ngrx/store';
import { EMPTY, Observable, of } from 'rxjs';
import { catchError, map, switchMap, withLatestFrom } from 'rxjs/operators';

import { EnvContextService } from '../../../../core/context/env-context.service';
import { normalizeApiError } from '../../../../core/http/http-error.util';
import { ProcessInstanceService } from '../../services/process-instance.service';

import { ProcessInstanceHistoryActions, ProcessInstanceHistorySection } from './process-instance-history.action';

import { HistorySectionState, ProcessInstanceHistoryState } from '../types/process-instance-history.state';
import { Pagination } from '../../models';

@Injectable()
export class ProcessInstanceHistoryEffects {
  private readonly actions$ = inject(Actions);
  private readonly store = inject(Store<{ processInstanceHistory: ProcessInstanceHistoryState }>);
  private readonly api = inject(ProcessInstanceService);
  private readonly env = inject(EnvContextService);

  // ==========================================================================
  // US-016: Load metadata tổng
  // ==========================================================================
  readonly loadHistory$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceHistoryActions.loadHistory),
      switchMap(({ id }) =>
        this.api.processInstanceGetHistory(this.env.current(), id).pipe(
          map((response) => {
            const data = response?.data;
            if (!data) {
              return ProcessInstanceHistoryActions.loadHistoryFailure({
                error: normalizeApiError(new Error('Empty history response')),
              });
            }
            return ProcessInstanceHistoryActions.loadHistorySuccess({ response: data });
          }),
          catchError((error) =>
            of(ProcessInstanceHistoryActions.loadHistoryFailure({ error: normalizeApiError(error) })),
          ),
        ),
      ),
    ),
  );

  // ==========================================================================
  // US-016/S3: Element History (phân trang server-side)
  // ==========================================================================
  readonly loadElementHistory$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceHistoryActions.loadElementHistory),
      switchMap(({ id, page, pageSize, sortBy, sortDir }) =>
        this.api.processInstanceGetElementHistory(this.env.current(), id, page, pageSize, sortBy, sortDir).pipe(
          map((response) =>
            ProcessInstanceHistoryActions.loadElementHistorySuccess({
              items: response.data ?? [],
              pagination: this.resolvePagination(response.pagination, pageSize),
            }),
          ),
          catchError((error) =>
            of(ProcessInstanceHistoryActions.loadElementHistoryFailure({ error: normalizeApiError(error) })),
          ),
        ),
      ),
    ),
  );

  // ==========================================================================
  // US-016/S3: Variable History
  // ==========================================================================
  readonly loadVariableHistory$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceHistoryActions.loadVariableHistory),
      switchMap(({ id, page, pageSize, sortBy, sortDir }) =>
        this.api.processInstanceGetVariableHistory(this.env.current(), id, page, pageSize, sortBy, sortDir).pipe(
          map((response) =>
            ProcessInstanceHistoryActions.loadVariableHistorySuccess({
              items: response.data ?? [],
              pagination: this.resolvePagination(response.pagination, pageSize),
            }),
          ),
          catchError((error) =>
            of(ProcessInstanceHistoryActions.loadVariableHistoryFailure({ error: normalizeApiError(error) })),
          ),
        ),
      ),
    ),
  );

  // ==========================================================================
  // US-016/S3: Incident History
  // ==========================================================================
  readonly loadIncidentHistory$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceHistoryActions.loadIncidentHistory),
      switchMap(({ id, page, pageSize, sortBy, sortDir }) =>
        this.api.processInstanceGetIncidentHistory(this.env.current(), id, page, pageSize, sortBy, sortDir).pipe(
          map((response) =>
            ProcessInstanceHistoryActions.loadIncidentHistorySuccess({
              items: response.data ?? [],
              pagination: this.resolvePagination(response.pagination, pageSize),
            }),
          ),
          catchError((error) =>
            of(ProcessInstanceHistoryActions.loadIncidentHistoryFailure({ error: normalizeApiError(error) })),
          ),
        ),
      ),
    ),
  );

  // ==========================================================================
  // US-016/S3: Admin Actions
  // ==========================================================================
  readonly loadAdminActions$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceHistoryActions.loadAdminActions),
      switchMap(({ id, page, pageSize, sortBy, sortDir }) =>
        this.api.processInstanceGetAdminActions(this.env.current(), id, page, pageSize, sortBy, sortDir).pipe(
          map((response) =>
            ProcessInstanceHistoryActions.loadAdminActionsSuccess({
              items: response.data ?? [],
              pagination: this.resolvePagination(response.pagination, pageSize),
            }),
          ),
          catchError((error) =>
            of(ProcessInstanceHistoryActions.loadAdminActionsFailure({ error: normalizeApiError(error) })),
          ),
        ),
      ),
    ),
  );

  // ==========================================================================
  // US-016/S4: Token Moves (không phân trang)
  // ==========================================================================
  readonly loadTokenMoves$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceHistoryActions.loadTokenMoves),
      switchMap(({ id }) =>
        this.api.processInstanceGetTokenMoves(this.env.current(), id).pipe(
          map((response) =>
            ProcessInstanceHistoryActions.loadTokenMovesSuccess({
              items: response.data ?? [],
            }),
          ),
          catchError((error) =>
            of(ProcessInstanceHistoryActions.loadTokenMovesFailure({ error: normalizeApiError(error) })),
          ),
        ),
      ),
    ),
  );

  // ==========================================================================
  // Change Section Page: dispatch lại loadXxxHistory với page mới
  // ==========================================================================
  readonly changeSectionPage$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceHistoryActions.changeSectionPage),
      withLatestFrom(this.store.select((s) => s.processInstanceHistory)),
      switchMap(([{ section, page }, state]) => {
        const id = state?.instanceId;
        const pageSize = state?.pageSize ?? 20;
        if (!id) {
          return EMPTY;
        }
        return of(this.buildSectionLoadAction(section, id, page, pageSize));
      }),
    ),
  );

  // ==========================================================================
  // Load More: tăng page hiện tại +1, giữ loadingMore=true để append
  // ==========================================================================
  readonly loadMoreSection$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceHistoryActions.loadMoreSection),
      withLatestFrom(this.store.select((s) => s.processInstanceHistory)),
      switchMap(([{ section }, state]) => {
        const id = state?.instanceId;
        const pageSize = state?.pageSize ?? 20;
        if (!id) {
          return EMPTY;
        }

        const sectionState = this.getSectionState(state, section);
        const currentPage = sectionState?.pagination?.page ?? 0;
        const totalPages = sectionState?.pagination?.totalPages ?? 0;
        const nextPage = currentPage + 1;

        if (totalPages > 0 && nextPage > totalPages) {
          return EMPTY;
        }

        return of(this.buildSectionLoadAction(section, id, nextPage, pageSize));
      }),
    ),
  );

  // ==========================================================================
  // Helpers
  // ==========================================================================
  private buildSectionLoadAction(
    section: ProcessInstanceHistorySection,
    id: string,
    page: number,
    pageSize: number,
  ): Action {
    switch (section) {
      case 'elements':
        return ProcessInstanceHistoryActions.loadElementHistory({ id, page, pageSize });
      case 'variables':
        return ProcessInstanceHistoryActions.loadVariableHistory({ id, page, pageSize });
      case 'incidents':
        return ProcessInstanceHistoryActions.loadIncidentHistory({ id, page, pageSize });
      case 'admin':
        return ProcessInstanceHistoryActions.loadAdminActions({ id, page, pageSize });
    }
  }

  private getSectionState(
    state: ProcessInstanceHistoryState | undefined,
    section: ProcessInstanceHistorySection,
  ): HistorySectionState<unknown> | null {
    if (!state) {
      return null;
    }
    switch (section) {
      case 'elements':
        return state.elements;
      case 'variables':
        return state.variables;
      case 'incidents':
        return state.incidents;
      case 'admin':
        return state.adminActions;
    }
  }

  private resolvePagination(incoming: Pagination | undefined, fallbackPageSize: number): Pagination {
    return (
      incoming ?? {
        page: 1,
        pageSize: fallbackPageSize,
        totalItems: 0,
        totalPages: 0,
      }
    );
  }
}
