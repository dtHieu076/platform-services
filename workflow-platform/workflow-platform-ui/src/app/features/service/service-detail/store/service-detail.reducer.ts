import { createReducer, on } from '@ngrx/store';
import { ServiceDetailState, initialServiceDetailState } from '../types/service-detail.state';
import { ServiceDetailActions } from './service-detail.action';

export const serviceDetailReducer = createReducer(
  initialServiceDetailState,
  on(ServiceDetailActions.loadDetail, (state) => ({
    ...state,
    status: 'loading',
    error: null,
  })),
  on(ServiceDetailActions.loadDetailSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    detail: response,
  })),
  on(ServiceDetailActions.loadDetailFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(ServiceDetailActions.issueCredential, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(ServiceDetailActions.issueCredentialSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    credential: response,
  })),
  on(ServiceDetailActions.issueCredentialFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  on(ServiceDetailActions.updateTopicPermissions, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(ServiceDetailActions.updateTopicPermissionsSuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded',
  })),
  on(ServiceDetailActions.updateTopicPermissionsFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  on(ServiceDetailActions.healthCheck, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(ServiceDetailActions.healthCheckSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    healthCheckResult: response,
  })),
  on(ServiceDetailActions.healthCheckFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  on(ServiceDetailActions.updateService, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(ServiceDetailActions.updateServiceSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    detail: response,
  })),
  on(ServiceDetailActions.updateServiceFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  on(ServiceDetailActions.reset, () => ({
    ...initialServiceDetailState,
  })),
);
