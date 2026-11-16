import { createFeatureSelector } from '@ngrx/store';
import { createReducer, on } from '@ngrx/store';
import {
  ProcessDefinitionDetailState,
  initialProcessDefinitionDetailState,
} from '../types/process-definition-detail.state';
import { ProcessDefinitionDetailActions } from './process-definition-detail.action';

export const processDefinitionDetailReducer = createReducer(
  initialProcessDefinitionDetailState,

  on(ProcessDefinitionDetailActions.loadDetail, (state, { id }) => ({
    ...state,
    status: 'loading' as const,
    error: null,
    lastLoadParams: { id },
  })),

  on(ProcessDefinitionDetailActions.refreshDetail, (state) => ({
    ...state,
    status: 'loading' as const,
    error: null,
  })),

  on(ProcessDefinitionDetailActions.loadDetailSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded' as const,
    detail: response,
  })),
  on(ProcessDefinitionDetailActions.loadPerformanceInsights, (state) => ({
    ...state,
    performanceInsightsStatus: 'loading' as const,
    performanceInsightsError: null,
  })),
  on(ProcessDefinitionDetailActions.loadPerformanceInsightsSuccess, (state, { items }) => ({
    ...state,
    performanceInsightsStatus: 'succeeded' as const,
    performanceInsights: items,
  })),
  on(ProcessDefinitionDetailActions.loadPerformanceInsightsFailure, (state, { error }) => ({
    ...state,
    performanceInsightsStatus: 'failed' as const,
    performanceInsightsError: error,
  })),
  on(ProcessDefinitionDetailActions.loadDetailFailure, (state, { error }) => ({
    ...state,
    status: 'failed' as const,
    error,
  })),

  on(ProcessDefinitionDetailActions.loadVersionXml, (state) => ({
    ...state,
    versionXmlStatus: 'loading' as const,
    versionXmlError: null,
  })),

  on(ProcessDefinitionDetailActions.loadVersionXmlSuccess, (state, { versionNumber, bpmnXml }) => ({
    ...state,
    versionXmlStatus: 'succeeded' as const,
    versionXmlMap: { ...state.versionXmlMap, [versionNumber]: bpmnXml },
  })),

  on(ProcessDefinitionDetailActions.loadVersionXmlFailure, (state, { error }) => ({
    ...state,
    versionXmlStatus: 'failed' as const,
    versionXmlError: error,
  })),

  on(ProcessDefinitionDetailActions.clearVersionXml, (state) => ({
    ...state,
    versionXmlStatus: 'idle' as const,
    versionXmlMap: {},
    versionXmlError: null,
  })),

  on(ProcessDefinitionDetailActions.loadReferencedTopics, (state) => ({
    ...state,
    referencedTopicsStatus: 'loading' as const,
    referencedTopicsError: null,
  })),

  on(ProcessDefinitionDetailActions.loadReferencedTopicsSuccess, (state, { response }) => ({
    ...state,
    referencedTopicsStatus: 'succeeded' as const,
    referencedTopics: response,
  })),

  on(ProcessDefinitionDetailActions.loadReferencedTopicsFailure, (state, { error }) => ({
    ...state,
    referencedTopicsStatus: 'failed' as const,
    referencedTopicsError: error,
  })),

  on(
    ProcessDefinitionDetailActions.suspend,
    ProcessDefinitionDetailActions.activate,
    ProcessDefinitionDetailActions.archive,
    ProcessDefinitionDetailActions.unarchive,
    ProcessDefinitionDetailActions.changeOwner,
    ProcessDefinitionDetailActions.updateMetadata,
    (state) => ({
      ...state,
      actionStatus: 'loading' as const,
      actionError: null,
    }),
  ),

  on(ProcessDefinitionDetailActions.suspendSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded' as const,
    lastSuspendedInstanceCount: response.suspendedInstanceCount ?? 0,
    detail: state.detail ? { ...state.detail, status: response.status ?? state.detail.status } : null,
  })),

  on(
    ProcessDefinitionDetailActions.activateSuccess,
    ProcessDefinitionDetailActions.archiveSuccess,
    ProcessDefinitionDetailActions.unarchiveSuccess,
    ProcessDefinitionDetailActions.changeOwnerSuccess,
    ProcessDefinitionDetailActions.updateMetadataSuccess,
    (state, { response }) => ({
      ...state,
      actionStatus: 'succeeded' as const,
      detail: state.detail
        ? {
            ...state.detail,
            status: response.status ?? state.detail.status,
            ownerTeamId: response.ownerTeamId ?? state.detail.ownerTeamId,
            ownerTeamName: response.ownerTeamName ?? state.detail.ownerTeamName,
            tags: response.tags ?? state.detail.tags,
          }
        : null,
    }),
  ),

  on(
    ProcessDefinitionDetailActions.suspendFailure,
    ProcessDefinitionDetailActions.activateFailure,
    ProcessDefinitionDetailActions.archiveFailure,
    ProcessDefinitionDetailActions.unarchiveFailure,
    ProcessDefinitionDetailActions.changeOwnerFailure,
    ProcessDefinitionDetailActions.updateMetadataFailure,
    (state, { error }) => ({
      ...state,
      actionStatus: 'failed' as const,
      actionError: error,
    }),
  ),

  on(ProcessDefinitionDetailActions.loadDiff, (state) => ({
    ...state,
    diffStatus: 'loading' as const,
    diffError: null,
  })),

  on(ProcessDefinitionDetailActions.loadDiffSuccess, (state, { response }) => ({
    ...state,
    diffStatus: 'succeeded' as const,
    diffResult: response,
  })),

  on(ProcessDefinitionDetailActions.loadDiffFailure, (state, { error }) => ({
    ...state,
    diffStatus: 'failed' as const,
    diffError: error,
  })),

  on(ProcessDefinitionDetailActions.resetDiff, (state) => ({
    ...state,
    diffStatus: 'idle' as const,
    diffResult: null,
    diffError: null,
  })),

  on(ProcessDefinitionDetailActions.migrateInstances, (state) => ({
    ...state,
    migrationStatus: 'loading' as const,
    migrationError: null,
  })),

  on(ProcessDefinitionDetailActions.migrateInstancesSuccess, (state, { response }) => ({
    ...state,
    migrationStatus: 'succeeded' as const,
    migrationResult: response,
  })),

  on(ProcessDefinitionDetailActions.migrateInstancesFailure, (state, { error }) => ({
    ...state,
    migrationStatus: 'failed' as const,
    migrationError: error,
  })),

  on(ProcessDefinitionDetailActions.resetMigration, (state) => ({
    ...state,
    migrationStatus: 'idle' as const,
    migrationResult: null,
    migrationError: null,
  })),

  on(ProcessDefinitionDetailActions.clearActionError, (state) => ({
    ...state,
    actionError: null,
    actionStatus: state.actionStatus === 'failed' ? ('idle' as const) : state.actionStatus,
  })),

  on(ProcessDefinitionDetailActions.clearLoadError, (state) => ({
    ...state,
    error: null,
    status: state.status === 'failed' ? ('idle' as const) : state.status,
  })),

  on(ProcessDefinitionDetailActions.reset, () => ({ ...initialProcessDefinitionDetailState })),

  // Thêm vào cuối createReducer (trước dấu ) kết thúc):

  // BPMN Design Review

  on(ProcessDefinitionDetailActions.loadReview, (state) => ({
    ...state,
    reviewStatus: 'loading' as const,
    reviewError: null,
  })),

  on(ProcessDefinitionDetailActions.loadReviewSuccess, (state, { versionNumber, review }) => ({
    ...state,
    reviewStatus: 'succeeded' as const,
    reviewsByVersion: { ...state.reviewsByVersion, [versionNumber]: review },
  })),

  on(ProcessDefinitionDetailActions.loadReviewFailure, (state, { error }) => ({
    ...state,
    reviewStatus: 'failed' as const,
    reviewError: error,
  })),

  on(ProcessDefinitionDetailActions.triggerReview, (state) => ({
    ...state,
    reviewStatus: 'loading' as const,
    reviewError: null,
  })),

  on(ProcessDefinitionDetailActions.triggerReviewSuccess, (state, { versionNumber, review }) => ({
    ...state,
    reviewStatus: 'succeeded' as const,
    reviewsByVersion: { ...state.reviewsByVersion, [versionNumber]: review },
  })),

  on(ProcessDefinitionDetailActions.triggerReviewFailure, (state, { error }) => ({
    ...state,
    reviewStatus: 'failed' as const,
    reviewError: error,
  })),

  on(ProcessDefinitionDetailActions.acceptFinding, (state, { findingId }) => ({
    ...state,
    acceptingFindingIds: [...state.acceptingFindingIds, findingId],
  })),

  on(ProcessDefinitionDetailActions.acceptFindingSuccess, (state, { finding, versionNumber }) => {
    const current = state.reviewsByVersion[versionNumber];
    if (!current) return state;
    return {
      ...state,
      reviewsByVersion: {
        ...state.reviewsByVersion,
        [versionNumber]: {
          ...current,
          findings: current.findings.map((f) => (f.id === finding.id ? finding : f)),
        },
      },
      acceptingFindingIds: state.acceptingFindingIds.filter((id) => id !== finding.id),
    };
  }),

  on(ProcessDefinitionDetailActions.acceptFindingFailure, (state, { error }) => ({
    ...state,
    reviewError: error,
    acceptingFindingIds: [],
  })),

  on(ProcessDefinitionDetailActions.dismissFinding, (state, { findingId }) => ({
    ...state,
    dismissingFindingIds: [...state.dismissingFindingIds, findingId],
  })),

  on(ProcessDefinitionDetailActions.dismissFindingSuccess, (state, { finding, versionNumber }) => {
    const current = state.reviewsByVersion[versionNumber];
    if (!current) return state;
    return {
      ...state,
      reviewsByVersion: {
        ...state.reviewsByVersion,
        [versionNumber]: {
          ...current,
          findings: current.findings.map((f) => (f.id === finding.id ? finding : f)),
        },
      },
      dismissingFindingIds: state.dismissingFindingIds.filter((id) => id !== finding.id),
    };
  }),

  on(ProcessDefinitionDetailActions.dismissFindingFailure, (state, { error }) => ({
    ...state,
    reviewError: error,
    dismissingFindingIds: [],
  })),

  on(ProcessDefinitionDetailActions.resetReview, (state) => ({
    ...state,
    reviewStatus: 'idle' as const,
    reviewsByVersion: {},
    reviewError: null,
    acceptingFindingIds: [],
    dismissingFindingIds: [],
  })),
);

export const selectProcessDefinitionDetailState =
  createFeatureSelector<ProcessDefinitionDetailState>('processDefinitionDetail');
