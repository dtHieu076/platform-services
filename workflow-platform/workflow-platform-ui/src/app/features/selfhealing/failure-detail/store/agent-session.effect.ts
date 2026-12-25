import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, filter, map, switchMap, withLatestFrom } from 'rxjs/operators';
import { FailureDetailActions } from './failure-detail.action';
import { normalizeApiError } from '../../../../core/http/http-error.util';
import { AgentSessionService } from '../../services/agent-session.service';
import { AgentSessionActions } from './agent-session.action';
import { selectAgentSessionState } from './agent-session.reducer';
import type { AgentSessionState } from '../types/agent-session.state';

@Injectable()
export class AgentSessionEffects {
  private readonly actions$ = inject(Actions);
  private readonly store = inject(Store<{ agentSession: AgentSessionState }>);
  private readonly api = inject(AgentSessionService);

  readonly loadSessions$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AgentSessionActions.loadSessions),
      switchMap(({ failureId }) =>
        this.api.list(failureId).pipe(
          map((res) => AgentSessionActions.loadSessionsSuccess({ sessions: res.data ?? [] })),
          catchError((err) => of(AgentSessionActions.loadSessionsFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly resume$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AgentSessionActions.resumeSession),
      switchMap(({ sessionId }) =>
        this.api.resume(sessionId).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');

            return AgentSessionActions.resumeSessionSuccess({
              session: res.data,
            });
          }),
          catchError((err) =>
            of(
              AgentSessionActions.resumeSessionFailure({
                error: normalizeApiError(err),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  readonly loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AgentSessionActions.loadDetail),
      switchMap(({ sessionId }) =>
        this.api.detail(sessionId).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return AgentSessionActions.loadDetailSuccess({ session: res.data });
          }),
          catchError((err) => of(AgentSessionActions.loadDetailFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly investigate$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AgentSessionActions.startInvestigation),
      switchMap(({ failureId }) =>
        this.api.investigate(failureId).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return AgentSessionActions.startInvestigationSuccess({ session: res.data });
          }),
          catchError((err) => of(AgentSessionActions.startInvestigationFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly cancel$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AgentSessionActions.cancelSession),
      switchMap(({ sessionId, reason }) =>
        this.api.cancel(sessionId, reason).pipe(
          map(() => AgentSessionActions.cancelSessionSuccess({ sessionId })),
          catchError((err) => of(AgentSessionActions.cancelSessionFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly answer$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AgentSessionActions.answerQuestion),
      switchMap(({ sessionId, answer }) =>
        this.api.answer(sessionId, answer).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return AgentSessionActions.answerQuestionSuccess({ session: res.data });
          }),
          catchError((err) => of(AgentSessionActions.answerQuestionFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );
  readonly loadReport$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AgentSessionActions.loadReport),
      switchMap(({ sessionId }) =>
        this.api.getReport(sessionId).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return AgentSessionActions.loadReportSuccess({ report: res.data });
          }),
          catchError((err) => of(AgentSessionActions.loadReportFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );
  readonly refreshFailureAfterResume$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AgentSessionActions.resumeSessionSuccess),
      map(() => FailureDetailActions.refresh()),
    ),
  );
  /** Sau cancel/answer → refresh list (để cập nhật trạng thái mới). */
  readonly reloadAfterChange$ = createEffect(() =>
    this.actions$.pipe(
      ofType(
        AgentSessionActions.cancelSessionSuccess,
        AgentSessionActions.answerQuestionSuccess,
        AgentSessionActions.resumeSessionSuccess,
      ),
      withLatestFrom(this.store.select(selectAgentSessionState)),
      filter(([, state]) => !!state.currentFailureId),
      map(([, state]) => AgentSessionActions.loadSessions({ failureId: state.currentFailureId! })),
    ),
  );
}
