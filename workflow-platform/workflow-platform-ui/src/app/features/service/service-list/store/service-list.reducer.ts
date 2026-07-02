import { createReducer, on } from '@ngrx/store';
import { ServiceListState, initialServiceListState } from '../types/service-list.state';
import { ServiceListActions } from './service-list.action';

export const serviceListReducer = createReducer(
  initialServiceListState,
  on(ServiceListActions.loadList, (state) => ({
    ...state,
    status: 'loading',
    error: null,
  })),
  on(ServiceListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    items: response.data || [],
    pagination: response.pagination || null,
  })),
  on(ServiceListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(ServiceListActions.reset, () => ({
    ...initialServiceListState,
  })),
);
