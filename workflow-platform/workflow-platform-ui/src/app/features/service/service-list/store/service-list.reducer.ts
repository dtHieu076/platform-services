import { createReducer, on } from '@ngrx/store';
import { initialServiceListState } from '../types/service-list.state';
import { ServiceListActions } from './service-list.action';

export const serviceListReducer = createReducer(
  initialServiceListState,

  on(ServiceListActions.loadList, (state, { filter }) => ({
    ...state,
    status: 'loading',
    filter,
    error: null
  })),
  on(ServiceListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    items: response.data || [],
    pagination: response.pagination || null
  })),
  on(ServiceListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error
  })),

  on(ServiceListActions.setFilter, (state, { filter }) => ({
    ...state,
    filter: { ...state.filter, ...filter, page: 1 }
  })),
  on(ServiceListActions.clearFilter, (state) => ({
    ...state,
    filter: { page: 1, pageSize: 20 }
  })),

  on(ServiceListActions.registerService, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null
  })),
  on(ServiceListActions.registerServiceSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    items: [response, ...state.items]
  })),
  on(ServiceListActions.registerServiceFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error
  })),

  on(ServiceListActions.deleteService, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null
  })),
  on(ServiceListActions.deleteServiceSuccess, (state, { id }) => ({
    ...state,
    actionStatus: 'succeeded',
    items: state.items.filter(item => item.id !== id)
  })),
  on(ServiceListActions.deleteServiceFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error
  })),

  // NEW – Bulk suspend handlers
  on(ServiceListActions.bulkSuspend, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null
  })),
  on(ServiceListActions.bulkSuspendSuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded'
  })),
  on(ServiceListActions.bulkSuspendFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error
  })),

  on(ServiceListActions.reset, () => ({ ...initialServiceListState }))
);
