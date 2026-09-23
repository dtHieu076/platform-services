import { createFeatureSelector } from '@ngrx/store';
﻿import { createReducer, on } from '@ngrx/store';
import { IncidentDetailState, initialIncidentDetailState } from '../types/incident-detail.state';
import { IncidentDetailActions } from './incident-detail.action';

export const incidentDetailReducer = createReducer(
  initialIncidentDetailState,

  on(IncidentDetailActions.loadDetail, (state, { id }) => ({
    ...state,
    status: 'loading' as const,
    error: null,
    lastLoadId: id,
  })),
  on(IncidentDetailActions.refreshDetail, (state) => ({
    ...state,
    status: 'loading' as const,
    error: null,
  })),
  on(IncidentDetailActions.loadDetailSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded' as const,
    detail: response,
  })),
  on(IncidentDetailActions.loadDetailFailure, (state, { error }) => ({
    ...state,
    status: 'failed' as const,
    error,
  })),

  // Retry / Resolve
  on(
    IncidentDetailActions.retry,
    IncidentDetailActions.resolve,
    (state) => ({
      ...state,
      actionStatus: 'loading' as const,
      actionError: null,
    }),
  ),
  on(IncidentDetailActions.retrySuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded' as const,
    confirmingAction: null,
  })),
  on(IncidentDetailActions.resolveSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded' as const,
    detail: response,
    confirmingAction: null,
  })),
  on(
    IncidentDetailActions.retryFailure,
    IncidentDetailActions.resolveFailure,
    (state, { error }) => ({
      ...state,
      actionStatus: 'failed' as const,
      actionError: error,
    }),
  ),

  // Add / Delete comment
  on(
    IncidentDetailActions.addComment,
    IncidentDetailActions.deleteComment,
    (state) => ({
      ...state,
      commentStatus: 'loading' as const,
      commentError: null,
    }),
  ),
  on(IncidentDetailActions.addCommentSuccess, (state, { response }) => ({
    ...state,
    commentStatus: 'succeeded' as const,
    detail: response,
  })),
  on(IncidentDetailActions.deleteCommentSuccess, (state, { commentId }) => ({
    ...state,
    commentStatus: 'succeeded' as const,
    detail: state.detail
      ? {
        ...state.detail,
        comments: (state.detail.comments || []).filter((c: any) => c.id !== commentId),
      }
      : null,
  })),
  on(
    IncidentDetailActions.addCommentFailure,
    IncidentDetailActions.deleteCommentFailure,
    (state, { error }) => ({
      ...state,
      commentStatus: 'failed' as const,
      commentError: error,
    }),
  ),

  // Confirm dialog
  on(IncidentDetailActions.setConfirmingAction, (state, { action }) => ({
    ...state,
    confirmingAction: action,
  })),

  // Errors
  on(IncidentDetailActions.clearActionError, (state) => ({
    ...state,
    actionError: null,
    actionStatus: state.actionStatus === 'failed' ? ('idle' as const) : state.actionStatus,
  })),
  on(IncidentDetailActions.clearLoadError, (state) => ({
    ...state,
    error: null,
    status: state.status === 'failed' ? ('idle' as const) : state.status,
  })),
  on(IncidentDetailActions.reset, () => ({ ...initialIncidentDetailState })),
);

export const selectIncidentDetailState = createFeatureSelector<IncidentDetailState>('incidentDetail');
