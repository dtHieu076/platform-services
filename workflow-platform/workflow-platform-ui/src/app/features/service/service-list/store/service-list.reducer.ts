import { createFeatureSelector, createReducer, on } from '@ngrx/store';
import { initialServiceListState, ServiceListState } from '../types/service-list.state';
import { ServiceListActions } from './service-list.action';

export const serviceListReducer = createReducer(
    initialServiceListState,

    on(ServiceListActions.loadList, (state, { filter }): ServiceListState => ({
        ...state,
        status: 'loading',
        filter: {
            ...state.filter,
            ...filter,
        },
        error: null,
    })),
    on(ServiceListActions.loadListSuccess, (state, { items, pagination }): ServiceListState => ({
        ...state,
        status: 'succeeded',
        items,
        pagination,
        error: null,
    })),
    on(ServiceListActions.loadListFailure, (state, { error }) => ({
        ...state,
        status: 'failed',
        error,
    })),
    on(ServiceListActions.setFilter, (state, { filter }): ServiceListState => ({
        ...state,
        filter: {
            ...state.filter,
            ...filter,
        },
    })),
    on(ServiceListActions.clearFilter, (state): ServiceListState => ({
        ...state,
        filter: {
            page: 1,
            pageSize: 20,
        },
    })),
    on(
        ServiceListActions.registerService,
        (state): ServiceListState => ({
            ...state,
            actionStatus: 'loading',
            actionError: null,
            registeredService: null,
        })
    ),

    on(
        ServiceListActions.registerServiceSuccess,
        (state, { response }): ServiceListState => ({
            ...state,
            actionStatus: 'succeeded',
            actionError: null,
            registeredService: response,
        })
    ),

    on(
        ServiceListActions.registerServiceFailure,
        (state, { error }): ServiceListState => ({
            ...state,
            actionStatus: 'failed',
            actionError: error,
            registeredService: null,
        })
    ),

    on(ServiceListActions.deleteService, (state) => ({
        ...state,
        actionStatus: 'loading',
        actionError: null,
        registeredService: null,
    })),
    on(ServiceListActions.deleteServiceSuccess, (state, { id }) => ({
        ...state,
        actionStatus: 'succeeded',
        items: state.items.filter((item) => item.id !== id),
    })),
    on(ServiceListActions.deleteServiceFailure, (state, { error }) => ({
        ...state,
        actionStatus: 'failed',
        actionError: error,
    })),
    on(ServiceListActions.bulkSuspend, (state) => ({
        ...state,
        actionStatus: 'loading',
        actionError: null,
        registeredService: null,
    })),
    on(ServiceListActions.bulkSuspendSuccess, (state) => ({
        ...state,
        actionStatus: 'succeeded',
    })),
    on(ServiceListActions.bulkSuspendFailure, (state, { error }) => ({
        ...state,
        actionStatus: 'failed',
        actionError: error,
    })),
    on(ServiceListActions.reset, () => ({ ...initialServiceListState }))
);

export const selectServiceListState = createFeatureSelector<ServiceListState>('serviceList');