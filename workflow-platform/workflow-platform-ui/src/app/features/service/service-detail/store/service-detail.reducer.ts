import { createReducer, on } from '@ngrx/store';
import { initialServiceDetailState } from '../types/service-detail.state';
import { ServiceDetailActions } from './service-detail.action';

export const serviceDetailReducer = createReducer(
  initialServiceDetailState,

  on(ServiceDetailActions.loadDetail, (state) => ({
    ...state,
    status: 'loading',
    error: null
  })),
  on(ServiceDetailActions.loadDetailSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    detail: response,
    activeWorkers: (response as any).activeWorkers || [],
    lockedJobs: (response as any).lockedJobs || [],
    healthCheckHistory: (response as any).healthCheckHistory || []
  })),
  on(ServiceDetailActions.loadDetailFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error
  })),

  on(ServiceDetailActions.issueCredential, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
    credential: null
  })),
  on(ServiceDetailActions.issueCredentialSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    credential: response
  })),
  on(ServiceDetailActions.issueCredentialFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error
  })),

  on(ServiceDetailActions.revokeCredential, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null
  })),
  // P0 – Filter credential bị revoked khỏi state
  on(ServiceDetailActions.revokeCredentialSuccess, (state, { credId }) => ({
    ...state,
    actionStatus: 'succeeded',
    detail: state.detail ? {
      ...state.detail,
      credentials: (state.detail as any).credentials?.filter((c: any) => c.id !== credId) ?? []
    } : null
  })),
  on(ServiceDetailActions.revokeCredentialFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error
  })),

  on(ServiceDetailActions.updateTopicPermissions, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null
  })),
  on(ServiceDetailActions.updateTopicPermissionsSuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded'
  })),
  on(ServiceDetailActions.updateTopicPermissionsFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error
  })),

  on(ServiceDetailActions.updateProcessPermissions, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null
  })),
  on(ServiceDetailActions.updateProcessPermissionsSuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded'
  })),
  on(ServiceDetailActions.updateProcessPermissionsFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error
  })),

  on(ServiceDetailActions.healthCheck, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
    healthCheckResult: null
  })),
  on(ServiceDetailActions.healthCheckSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    healthCheckResult: response
  })),
  on(ServiceDetailActions.healthCheckFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error
  })),

  on(ServiceDetailActions.updateService, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null
  })),
  on(ServiceDetailActions.updateServiceSuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded'
  })),
  on(ServiceDetailActions.updateServiceFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error
  })),

  on(ServiceDetailActions.suspendService, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null
  })),
  on(ServiceDetailActions.suspendServiceSuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded'
  })),
  on(ServiceDetailActions.suspendServiceFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error
  })),

  on(ServiceDetailActions.activateService, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null
  })),
  on(ServiceDetailActions.activateServiceSuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded'
  })),
  on(ServiceDetailActions.activateServiceFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error
  })),

  // P1 – Unregister
  on(ServiceDetailActions.unregisterService, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null
  })),
  on(ServiceDetailActions.unregisterServiceSuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded',
    detail: null
  })),
  on(ServiceDetailActions.unregisterServiceFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error
  })),

  on(ServiceDetailActions.reset, () => ({ ...initialServiceDetailState }))
);