// features/process-instance/process-instance-history/store/process-instance-history.reducer.ts

import { createFeatureSelector, createReducer, on } from '@ngrx/store';

import {
  ProcessInstanceHistoryState,
  initialProcessInstanceHistoryState,
} from '../types/process-instance-history.state';

import { ProcessInstanceHistoryActions } from './process-instance-history.action';

export const processInstanceHistoryReducer = createReducer(
  initialProcessInstanceHistoryState,

  // ==========================================================================
  // US-016: Metadata tổng của instance
  // ==========================================================================
  on(ProcessInstanceHistoryActions.loadHistory, (state, { id }) => ({
    ...state,
    instanceId: id,
    meta: {
      ...state.meta,
      status: 'loading' as const,
      error: null,
    },
  })),

  on(ProcessInstanceHistoryActions.loadHistorySuccess, (state, { response }) => ({
    ...state,
    meta: {
      ...state.meta,
      status: 'succeeded' as const,
      data: response,
      error: null,
    },
  })),

  on(ProcessInstanceHistoryActions.loadHistoryFailure, (state, { error }) => ({
    ...state,
    meta: {
      ...state.meta,
      status: 'failed' as const,
      error,
    },
  })),

  // ==========================================================================
  // US-016/S3: Element History
  // ==========================================================================
  on(ProcessInstanceHistoryActions.loadElementHistory, (state) => ({
    ...state,
    elements: {
      ...state.elements,
      status: 'loading' as const,
      error: null,
    },
  })),

  on(ProcessInstanceHistoryActions.loadElementHistorySuccess, (state, { items, pagination }) => ({
    ...state,
    elements: {
      ...state.elements,
      status: 'succeeded' as const,
      items: state.elements.loadingMore ? [...state.elements.items, ...items] : items,
      pagination,
      error: null,
      loadingMore: false,
    },
  })),

  on(ProcessInstanceHistoryActions.loadElementHistoryFailure, (state, { error }) => ({
    ...state,
    elements: {
      ...state.elements,
      status: 'failed' as const,
      error,
      loadingMore: false,
    },
  })),

  // ==========================================================================
  // US-016/S3: Variable History
  // ==========================================================================
  on(ProcessInstanceHistoryActions.loadVariableHistory, (state) => ({
    ...state,
    variables: {
      ...state.variables,
      status: 'loading' as const,
      error: null,
    },
  })),

  on(ProcessInstanceHistoryActions.loadVariableHistorySuccess, (state, { items, pagination }) => ({
    ...state,
    variables: {
      ...state.variables,
      status: 'succeeded' as const,
      items: state.variables.loadingMore ? [...state.variables.items, ...items] : items,
      pagination,
      error: null,
      loadingMore: false,
    },
  })),

  on(ProcessInstanceHistoryActions.loadVariableHistoryFailure, (state, { error }) => ({
    ...state,
    variables: {
      ...state.variables,
      status: 'failed' as const,
      error,
      loadingMore: false,
    },
  })),

  // ==========================================================================
  // US-016/S3: Incident History
  // ==========================================================================
  on(ProcessInstanceHistoryActions.loadIncidentHistory, (state) => ({
    ...state,
    incidents: {
      ...state.incidents,
      status: 'loading' as const,
      error: null,
    },
  })),

  on(ProcessInstanceHistoryActions.loadIncidentHistorySuccess, (state, { items, pagination }) => ({
    ...state,
    incidents: {
      ...state.incidents,
      status: 'succeeded' as const,
      items: state.incidents.loadingMore ? [...state.incidents.items, ...items] : items,
      pagination,
      error: null,
      loadingMore: false,
    },
  })),

  on(ProcessInstanceHistoryActions.loadIncidentHistoryFailure, (state, { error }) => ({
    ...state,
    incidents: {
      ...state.incidents,
      status: 'failed' as const,
      error,
      loadingMore: false,
    },
  })),

  // ==========================================================================
  // US-016/S3: Admin Actions
  // ==========================================================================
  on(ProcessInstanceHistoryActions.loadAdminActions, (state) => ({
    ...state,
    adminActions: {
      ...state.adminActions,
      status: 'loading' as const,
      error: null,
    },
  })),

  on(ProcessInstanceHistoryActions.loadAdminActionsSuccess, (state, { items, pagination }) => ({
    ...state,
    adminActions: {
      ...state.adminActions,
      status: 'succeeded' as const,
      items: state.adminActions.loadingMore ? [...state.adminActions.items, ...items] : items,
      pagination,
      error: null,
      loadingMore: false,
    },
  })),

  on(ProcessInstanceHistoryActions.loadAdminActionsFailure, (state, { error }) => ({
    ...state,
    adminActions: {
      ...state.adminActions,
      status: 'failed' as const,
      error,
      loadingMore: false,
    },
  })),

  // ==========================================================================
  // US-016/S4: Token Moves (không phân trang)
  // ==========================================================================
  on(ProcessInstanceHistoryActions.loadTokenMoves, (state) => ({
    ...state,
    tokenMoves: {
      ...state.tokenMoves,
      status: 'loading' as const,
      error: null,
    },
  })),

  on(ProcessInstanceHistoryActions.loadTokenMovesSuccess, (state, { items }) => ({
    ...state,
    tokenMoves: {
      status: 'succeeded' as const,
      items,
      error: null,
    },
  })),

  on(ProcessInstanceHistoryActions.loadTokenMovesFailure, (state, { error }) => ({
    ...state,
    tokenMoves: {
      ...state.tokenMoves,
      status: 'failed' as const,
      error,
    },
  })),

  // ==========================================================================
  // UI navigation
  // ==========================================================================
  on(ProcessInstanceHistoryActions.setActiveFilter, (state, { filter }) => ({
    ...state,
    activeFilter: filter,
  })),

  // changeSectionPage: reset loadingMore để success handler replace items.
  // Effect sẽ dispatch loadXxxHistory với page mới.
  on(ProcessInstanceHistoryActions.changeSectionPage, (state, { section }) => {
    switch (section) {
      case 'elements':
        return { ...state, elements: { ...state.elements, loadingMore: false } };
      case 'variables':
        return { ...state, variables: { ...state.variables, loadingMore: false } };
      case 'incidents':
        return { ...state, incidents: { ...state.incidents, loadingMore: false } };
      case 'admin':
        return { ...state, adminActions: { ...state.adminActions, loadingMore: false } };
      default:
        return state;
    }
  }),

  // loadMoreSection: bật loadingMore để success handler append.
  on(ProcessInstanceHistoryActions.loadMoreSection, (state, { section }) => {
    switch (section) {
      case 'elements':
        return { ...state, elements: { ...state.elements, loadingMore: true } };
      case 'variables':
        return { ...state, variables: { ...state.variables, loadingMore: true } };
      case 'incidents':
        return { ...state, incidents: { ...state.incidents, loadingMore: true } };
      case 'admin':
        return { ...state, adminActions: { ...state.adminActions, loadingMore: true } };
      default:
        return state;
    }
  }),

  // ==========================================================================
  // Reset
  // ==========================================================================
  on(ProcessInstanceHistoryActions.reset, () => ({
    ...initialProcessInstanceHistoryState,
  })),
);

export const selectProcessInstanceHistoryState =
  createFeatureSelector<ProcessInstanceHistoryState>('processInstanceHistory');
