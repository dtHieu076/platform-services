import { createReducer, on } from '@ngrx/store';
import { IncidentListState, initialIncidentListState } from '../types/incident-list.state';
import { IncidentListActions } from './incident-list.action';

export const incidentListReducer = createReducer(
  initialIncidentListState,
  on(IncidentListActions.loadList, (state) => ({
    ...state,
    status: 'loading',
    error: null,
  })),
  on(IncidentListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    items: response.data || [],
    pagination: response.pagination || null,
  })),
  on(IncidentListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(IncidentListActions.reset, () => ({
    ...initialIncidentListState,
  })),
);
