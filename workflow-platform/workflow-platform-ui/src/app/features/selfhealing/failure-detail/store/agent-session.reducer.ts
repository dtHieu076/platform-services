import { createFeatureSelector, createReducer, on } from '@ngrx/store';

import { AgentSessionActions } from './agent-session.action';
import {
  AgentSessionState,
  initialAgentSessionState,
} from '../types/agent-session.state';
import type { AgentSession } from '../../models';

function upsert(sessions: readonly AgentSession[], next: AgentSession): AgentSession[] {
  const existing = sessions.findIndex((s) => s.id === next.id);
  if (existing === -1) return [next, ...sessions];
  const copy = sessions.slice();
  copy[existing] = next;
  return copy;
}

export const agentSessionReducer = createReducer(
  initialAgentSessionState,

  on(AgentSessionActions.loadSessions, (state, { failureId }): AgentSessionState => ({
    ...state,
    currentFailureId: failureId,
    status: 'loading',
    error: null,
  })),
  on(AgentSessionActions.loadSessionsSuccess, (state, { sessions }): AgentSessionState => {
    const selectedId =
      state.selectedSessionId && sessions.some((s) => s.id === state.selectedSessionId)
        ? state.selectedSessionId
        : (sessions[0]?.id ?? null);
    return {
      ...state,
      status: 'succeeded',
      sessions,
      selectedSessionId: selectedId,
      detail: selectedId
        ? (sessions.find((s) => s.id === selectedId) ?? state.detail)
        : null,
      detailStatus: selectedId ? 'succeeded' : 'idle',
      error: null,
    };
  }),
  on(AgentSessionActions.loadSessionsFailure, (state, { error }): AgentSessionState => ({
    ...state,
    status: 'failed',
    error,
  })),

  on(AgentSessionActions.selectSession, (state, { sessionId }): AgentSessionState => {
    const fromList = state.sessions.find((s) => s.id === sessionId) ?? null;
    return {
      ...state,
      selectedSessionId: sessionId,
      detail: fromList ?? state.detail,
      detailStatus: fromList ? 'succeeded' : state.detailStatus,
    };
  }),

  on(AgentSessionActions.loadDetail, (state): AgentSessionState => ({
    ...state,
    detailStatus: 'loading',
    detailError: null,
  })),
  on(AgentSessionActions.loadDetailSuccess, (state, { session }): AgentSessionState => ({
    ...state,
    detailStatus: 'succeeded',
    detail: session,
    sessions: upsert(state.sessions, session),
  })),
  on(AgentSessionActions.loadDetailFailure, (state, { error }): AgentSessionState => ({
    ...state,
    detailStatus: 'failed',
    detailError: error,
  })),

  on(AgentSessionActions.startInvestigation, (state): AgentSessionState => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(AgentSessionActions.startInvestigationSuccess, (state, { session }): AgentSessionState => ({
    ...state,
    actionStatus: 'succeeded',
    sessions: upsert(state.sessions, session),
    selectedSessionId: session.id,
    detail: session,
    detailStatus: 'succeeded',
  })),
  on(AgentSessionActions.startInvestigationFailure, (state, { error }): AgentSessionState => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),

  on(AgentSessionActions.cancelSession, (state): AgentSessionState => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(AgentSessionActions.cancelSessionSuccess, (state): AgentSessionState => ({
    ...state,
    actionStatus: 'succeeded',
  })),
  on(AgentSessionActions.cancelSessionFailure, (state, { error }): AgentSessionState => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),

  on(AgentSessionActions.answerQuestion, (state): AgentSessionState => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(AgentSessionActions.answerQuestionSuccess, (state, { session }): AgentSessionState => ({
    ...state,
    actionStatus: 'succeeded',
    sessions: upsert(state.sessions, session),
    detail: state.detail?.id === session.id ? session : state.detail,
  })),
  on(AgentSessionActions.answerQuestionFailure, (state, { error }): AgentSessionState => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),

  on(AgentSessionActions.reset, (): AgentSessionState => ({ ...initialAgentSessionState })),
);

export const selectAgentSessionState = createFeatureSelector<AgentSessionState>('agentSession');