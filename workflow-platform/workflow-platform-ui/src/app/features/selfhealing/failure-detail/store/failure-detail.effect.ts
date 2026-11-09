import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, map, switchMap, withLatestFrom } from 'rxjs/operators';

import { normalizeApiError } from '../../../../core/http/http-error.util';
import { adaptFailureDetail } from '../../mappers/failure-detail.adapter';
import { FailureService } from '../../services/failure.service';
import { RemediationService } from '../../services/remediation.service';
import { FailureDetailActions } from './failure-detail.action';
import { selectFailureDetailState } from './failure-detail.reducer';
import type { FailureDetailState } from '../types/failure-detail.state';

@Injectable()
export class FailureDetailEffects {
  private readonly actions$ = inject(Actions);
  private readonly store = inject(Store<{ failureDetail: FailureDetailState }>);
  private readonly failureApi = inject(FailureService);
  private readonly remediationApi = inject(RemediationService);

  readonly loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(FailureDetailActions.loadDetail),
      switchMap(({ id }) =>
        this.failureApi.getById(id).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return FailureDetailActions.loadDetailSuccess({
              detail: adaptFailureDetail(res.data), // ← adapter
            });
          }),
          catchError((err) => of(FailureDetailActions.loadDetailFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly refresh$ = createEffect(() =>
    this.actions$.pipe(
      ofType(FailureDetailActions.refresh),
      withLatestFrom(this.store.select(selectFailureDetailState)),
      switchMap(([, state]) =>
        state.currentId
          ? of(FailureDetailActions.loadDetail({ id: state.currentId }))
          : of(
              FailureDetailActions.loadDetailFailure({
                error: { code: 'MISSING_ID', message: 'No failure selected' },
              }),
            ),
      ),
    ),
  );

  readonly approve$ = createEffect(() =>
    this.actions$.pipe(
      ofType(FailureDetailActions.approveAction),
      withLatestFrom(this.store.select(selectFailureDetailState)),
      switchMap(([{ failureId, actionId }, state]) => {
        const action = state.detail?.proposedActions.find((a) => a.id === actionId);
        if (!action) {
          return of(
            FailureDetailActions.approveActionFailure({
              error: { code: 'ACTION_NOT_FOUND', message: 'Proposed action not found' },
            }),
          );
        }
        return this.remediationApi
          .execute(failureId, { actionType: action.actionType, parameters: action.parameters })
          .pipe(
            switchMap(() => this.failureApi.getById(failureId)),
            map((res) => {
              if (!res.data) throw new Error('Empty response');
              return FailureDetailActions.approveActionSuccess({
                detail: adaptFailureDetail(res.data), // ← adapter
              });
            }),
            catchError((err) => of(FailureDetailActions.approveActionFailure({ error: normalizeApiError(err) }))),
          );
      }),
    ),
  );

  // Dùng endpoint /escalate thay vì /transition (BE không có /transition)
  readonly reject$ = createEffect(() =>
    this.actions$.pipe(
      ofType(FailureDetailActions.rejectAction),
      switchMap(({ failureId, reason }) =>
        this.failureApi.escalate(failureId, reason).pipe(
          switchMap(() => this.failureApi.getById(failureId)),
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return FailureDetailActions.rejectActionSuccess({
              detail: adaptFailureDetail(res.data), // ← adapter
            });
          }),
          catchError((err) => of(FailureDetailActions.rejectActionFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly escalate$ = createEffect(() =>
    this.actions$.pipe(
      ofType(FailureDetailActions.escalate),
      switchMap(({ failureId, reason }) =>
        this.failureApi.escalate(failureId, reason).pipe(
          switchMap(() => this.failureApi.getById(failureId)),
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return FailureDetailActions.escalateSuccess({
              detail: adaptFailureDetail(res.data), // ← adapter
            });
          }),
          catchError((err) => of(FailureDetailActions.escalateFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly runDryRun$ = createEffect(() =>
    this.actions$.pipe(
      ofType(FailureDetailActions.runDryRun),
      withLatestFrom(this.store.select(selectFailureDetailState)),
      switchMap(([{ failureId, actionId }, state]) => {
        const action = state.detail?.proposedActions.find((a) => a.id === actionId);
        if (!action) {
          return of(
            FailureDetailActions.runDryRunFailure({
              error: { code: 'ACTION_NOT_FOUND', message: 'Proposed action not found' },
            }),
          );
        }
        return this.remediationApi.dryRun(failureId).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return FailureDetailActions.runDryRunSuccess({ result: res.data });
          }),
          catchError((err) => of(FailureDetailActions.runDryRunFailure({ error: normalizeApiError(err) }))),
        );
      }),
    ),
  );

  readonly verifyNow$ = createEffect(() =>
    this.actions$.pipe(
      ofType(FailureDetailActions.verifyNow),
      switchMap(({ failureId }) =>
        this.remediationApi.verifyNow(failureId).pipe(
          switchMap(() => this.failureApi.getById(failureId)),
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return FailureDetailActions.verifyNowSuccess({
              detail: adaptFailureDetail(res.data),
            });
          }),
          catchError((err) => of(FailureDetailActions.verifyNowFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly approveAgentRun$ = createEffect(() =>
    this.actions$.pipe(
      ofType(FailureDetailActions.approveAgentRun),
      switchMap(({ failureId, runId }) =>
        this.remediationApi.approveRun(runId).pipe(
          switchMap(() => [
            FailureDetailActions.approveAgentRunSuccess(),
            FailureDetailActions.loadDetail({ id: failureId }),
          ]),
          catchError((err) =>
            of(
              FailureDetailActions.approveAgentRunFailure({
                error: normalizeApiError(err),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  readonly rejectAgentRun$ = createEffect(() =>
    this.actions$.pipe(
      ofType(FailureDetailActions.rejectAgentRun),
      switchMap(({ failureId, runId, reason }) =>
        this.remediationApi.rejectRun(runId, reason).pipe(
          switchMap(() => [
            FailureDetailActions.rejectAgentRunSuccess(),
            FailureDetailActions.loadDetail({ id: failureId }),
          ]),
          catchError((err) =>
            of(
              FailureDetailActions.rejectAgentRunFailure({
                error: normalizeApiError(err),
              }),
            ),
          ),
        ),
      ),
    ),
  );
}
