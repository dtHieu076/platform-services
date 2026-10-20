import { createFeatureSelector } from '@ngrx/store';
import { createReducer, on } from '@ngrx/store';
import { ServiceDetailState, initialServiceDetailState } from '../types/service-detail.state';
import { ServiceDetailActions } from './service-detail.action';
import { resolveRangeForPreset } from '../utils/metrics-range.util';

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
    healthCheckHistory: response.recentHealthChecks || [],
  })),
  on(ServiceDetailActions.loadDetailFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(ServiceDetailActions.loadWorkersForService, (state) => ({
    ...state,
    workersStatus: 'loading',
    workersError: null,
  })),
  on(ServiceDetailActions.loadWorkersForServiceSuccess, (state, { workers }) => ({
    ...state,
    workersStatus: 'succeeded',
    activeWorkers: workers,
    workersError: null,
  })),
  on(ServiceDetailActions.loadWorkersForServiceFailure, (state, { error }) => ({
    ...state,
    workersStatus: 'failed',
    workersError: error,
  })),

  on(ServiceDetailActions.issueCredential, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
    credential: null,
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

  on(ServiceDetailActions.revokeCredential, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(ServiceDetailActions.revokeCredentialSuccess, (state, { credId }) => ({
    ...state,
    actionStatus: 'succeeded',
    detail: state.detail
      ? {
          ...state.detail,
          credentials: state.detail.credentials.filter((c) => c.id !== credId),
        }
      : null,
  })),
  on(ServiceDetailActions.revokeCredentialFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),

  on(ServiceDetailActions.grantTopicPermission, ServiceDetailActions.revokeTopicPermission, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(ServiceDetailActions.grantTopicPermissionSuccess, ServiceDetailActions.revokeTopicPermissionSuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded',
  })),
  on(
    ServiceDetailActions.grantTopicPermissionFailure,
    ServiceDetailActions.revokeTopicPermissionFailure,
    (state, { error }) => ({
      ...state,
      actionStatus: 'failed',
      actionError: error,
    }),
  ),

  on(ServiceDetailActions.updateProcessPermissions, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(ServiceDetailActions.updateProcessPermissionsSuccess, (state, { items }): ServiceDetailState => ({
    ...state,
    actionStatus: 'succeeded',
    processPermissions: {
      status: 'succeeded',
      items,
      error: null,
    },
  })),
  on(ServiceDetailActions.updateProcessPermissionsFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),

  on(ServiceDetailActions.healthCheck, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
    healthCheckResult: null,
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
  on(ServiceDetailActions.updateServiceSuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded',
  })),
  on(ServiceDetailActions.updateServiceFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),

  on(ServiceDetailActions.suspendService, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(ServiceDetailActions.suspendServiceSuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded',
  })),
  on(ServiceDetailActions.suspendServiceFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),

  on(ServiceDetailActions.activateService, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(ServiceDetailActions.activateServiceSuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded',
  })),
  on(ServiceDetailActions.activateServiceFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),

  on(ServiceDetailActions.unregisterService, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(ServiceDetailActions.unregisterServiceSuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded',
    detail: null,
  })),
  on(ServiceDetailActions.unregisterServiceFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  // ==========================================================================
  // Topic Permissions — Grouped view
  // ==========================================================================
  on(ServiceDetailActions.loadGroupedTopicPermissions, (state): ServiceDetailState => ({
    ...state,
    topicPermissions: {
      ...state.topicPermissions,
      status: 'loading',
      error: null,
      filter: state.topicPermissions.filter,
    },
  })),

  on(ServiceDetailActions.loadGroupedTopicPermissionsSuccess, (state, { response }): ServiceDetailState => ({
    ...state,
    topicPermissions: {
      ...state.topicPermissions,
      status: 'succeeded',
      data: response,
      error: null,
      // Bỏ selection của các topic không còn tồn tại trong response mới
      selectedTopicIds: state.topicPermissions.selectedTopicIds.filter((id) =>
        response.processes.some((p) => p.topics.some((t) => t.topicId === id)),
      ),
    },
  })),

  on(ServiceDetailActions.loadGroupedTopicPermissionsFailure, (state, { error }): ServiceDetailState => ({
    ...state,
    topicPermissions: {
      ...state.topicPermissions,
      status: 'failed',
      error,
    },
  })),

  on(ServiceDetailActions.setTopicPermissionFilter, (state, { filter }): ServiceDetailState => ({
    ...state,
    topicPermissions: {
      ...state.topicPermissions,
      filter: { ...state.topicPermissions.filter, ...filter },
    },
  })),

  // ==========================================================================
  // Topic Permissions — Selection
  // ==========================================================================
  on(ServiceDetailActions.toggleTopicSelection, (state, { topicId }): ServiceDetailState => {
    const current = state.topicPermissions.selectedTopicIds;
    const next = current.includes(topicId) ? current.filter((id) => id !== topicId) : [...current, topicId];
    return {
      ...state,
      topicPermissions: { ...state.topicPermissions, selectedTopicIds: next },
    };
  }),

  on(ServiceDetailActions.selectAllVisibleTopics, (state, { topicIds }): ServiceDetailState => {
    const merged = new Set([...state.topicPermissions.selectedTopicIds, ...topicIds]);
    return {
      ...state,
      topicPermissions: {
        ...state.topicPermissions,
        selectedTopicIds: [...merged],
      },
    };
  }),

  on(ServiceDetailActions.clearTopicSelection, (state): ServiceDetailState => ({
    ...state,
    topicPermissions: { ...state.topicPermissions, selectedTopicIds: [] },
  })),

  on(ServiceDetailActions.bulkGrantTopicPermissions, (state): ServiceDetailState => ({
    ...state,
    topicPermissions: {
      ...state.topicPermissions,
      grantStatus: 'loading',
      grantResult: null,
      grantError: null,
    },
  })),

  on(ServiceDetailActions.bulkGrantTopicPermissionsSuccess, (state, { response }): ServiceDetailState => ({
    ...state,
    topicPermissions: {
      ...state.topicPermissions,
      grantStatus: 'succeeded',
      grantResult: response,
      grantError: null,
      // Clear selection sau khi grant xong
      selectedTopicIds: [],
    },
  })),

  on(ServiceDetailActions.bulkGrantTopicPermissionsFailure, (state, { error }): ServiceDetailState => ({
    ...state,
    topicPermissions: {
      ...state.topicPermissions,
      grantStatus: 'failed',
      grantError: error,
    },
  })),

  on(ServiceDetailActions.clearBulkGrantResult, (state): ServiceDetailState => ({
    ...state,
    topicPermissions: {
      ...state.topicPermissions,
      grantStatus: 'idle',
      grantResult: null,
      grantError: null,
    },
  })),
  // ==========================================================================
  // Tab navigation
  // ==========================================================================
  on(ServiceDetailActions.setActiveTab, (state, { tab }): ServiceDetailState => ({
    ...state,
    activeTab: tab,
  })),

  // ==========================================================================
  // Recent failures
  // ==========================================================================
  on(ServiceDetailActions.loadRecentFailures, (state): ServiceDetailState => ({
    ...state,
    recentFailures: { ...state.recentFailures, status: 'loading', error: null },
  })),

  on(ServiceDetailActions.loadRecentFailuresSuccess, (state, { items }): ServiceDetailState => ({
    ...state,
    recentFailures: { status: 'succeeded', items, error: null },
  })),

  on(ServiceDetailActions.loadRecentFailuresFailure, (state, { error }): ServiceDetailState => ({
    ...state,
    recentFailures: { ...state.recentFailures, status: 'failed', error },
  })),

  // ==========================================================================
  // Metrics
  // ==========================================================================
  on(ServiceDetailActions.loadServiceMetrics, (state): ServiceDetailState => ({
    ...state,
    metrics: { ...state.metrics, status: 'loading', error: null },
  })),

  on(ServiceDetailActions.loadServiceMetricsSuccess, (state, { items }): ServiceDetailState => ({
    ...state,
    metrics: { status: 'succeeded', items, error: null },
  })),

  on(ServiceDetailActions.loadServiceMetricsFailure, (state, { error }): ServiceDetailState => ({
    ...state,
    metrics: { ...state.metrics, status: 'failed', error },
  })),

  // ==========================================================================
  // Process permissions
  // ==========================================================================
  on(ServiceDetailActions.loadProcessPermissions, (state): ServiceDetailState => ({
    ...state,
    processPermissions: { ...state.processPermissions, status: 'loading', error: null },
  })),

  on(ServiceDetailActions.loadProcessPermissionsSuccess, (state, { items }): ServiceDetailState => ({
    ...state,
    processPermissions: { status: 'succeeded', items, error: null },
  })),

  on(ServiceDetailActions.loadProcessPermissionsFailure, (state, { error }): ServiceDetailState => ({
    ...state,
    processPermissions: { ...state.processPermissions, status: 'failed', error },
  })),
  // ==========================================================================
  // LIVE STATS
  // ==========================================================================
  on(ServiceDetailActions.loadLiveStats, (state): ServiceDetailState => ({
    ...state,
    liveStats: { ...state.liveStats, status: 'loading', error: null },
  })),

  on(ServiceDetailActions.loadLiveStatsSuccess, (state, { response }): ServiceDetailState => ({
    ...state,
    liveStats: { ...state.liveStats, status: 'succeeded', data: response, error: null },
  })),

  on(ServiceDetailActions.loadLiveStatsFailure, (state, { error }): ServiceDetailState => ({
    ...state,
    liveStats: { ...state.liveStats, status: 'failed', error },
  })),

  on(ServiceDetailActions.startLiveStatsPolling, (state): ServiceDetailState => state),
  on(ServiceDetailActions.stopLiveStatsPolling, (state): ServiceDetailState => state),

  on(ServiceDetailActions.selectLiveWorker, (state, { workerId }): ServiceDetailState => ({
    ...state,
    liveStats: { ...state.liveStats, selectedWorkerId: workerId },
  })),

  on(ServiceDetailActions.setLayoutOverride, (state, { mode }): ServiceDetailState => ({
    ...state,
    liveStats: { ...state.liveStats, layoutOverride: mode },
  })),

  on(ServiceDetailActions.hoverLiveTopic, (state, { topicName }): ServiceDetailState => ({
    ...state,
    liveStats: { ...state.liveStats, highlightedTopic: topicName },
  })),
  on(ServiceDetailActions.reset, () => ({ ...initialServiceDetailState })),
  // ==========================================================================
  // Service metrics — Range query (Phase 2)
  // ==========================================================================
  on(ServiceDetailActions.setMetricsRangePreset, (state, { preset, from, to }): ServiceDetailState => ({
    ...state,
    metricsRange: {
      ...state.metricsRange,
      filter: {
        ...state.metricsRange.filter,
        preset,
        from,
        to,
      },
    },
  })),

  on(ServiceDetailActions.setMetricsRangeCustom, (state, { from, to }): ServiceDetailState => ({
    ...state,
    metricsRange: {
      ...state.metricsRange,
      filter: {
        ...state.metricsRange.filter,
        preset: 'custom',
        from,
        to,
      },
    },
  })),

  on(ServiceDetailActions.setMetricsGranularity, (state, { granularity }): ServiceDetailState => ({
    ...state,
    metricsRange: {
      ...state.metricsRange,
      filter: {
        ...state.metricsRange.filter,
        granularity,
      },
    },
  })),

  on(ServiceDetailActions.toggleMetricsCompare, (state, { comparePrevious }): ServiceDetailState => ({
    ...state,
    metricsRange: {
      ...state.metricsRange,
      filter: {
        ...state.metricsRange.filter,
        comparePrevious,
      },
    },
  })),

  on(ServiceDetailActions.loadServiceMetricsRange, (state): ServiceDetailState => {
    // Nếu filter chưa có from/to (khởi tạo lần đầu) → fill từ preset.
    const filter = state.metricsRange.filter;
    const needsResolve = !filter.from || !filter.to;
    const resolved = needsResolve ? resolveRangeForPreset(filter.preset) : { from: filter.from, to: filter.to };

    return {
      ...state,
      metricsRange: {
        ...state.metricsRange,
        filter: {
          ...filter,
          from: resolved.from,
          to: resolved.to,
        },
        status: 'loading',
        error: null,
      },
    };
  }),

  on(ServiceDetailActions.loadServiceMetricsRangeSuccess, (state, { response }): ServiceDetailState => ({
    ...state,
    metricsRange: {
      ...state.metricsRange,
      status: 'succeeded',
      data: response,
      error: null,
    },
  })),

  on(ServiceDetailActions.loadServiceMetricsRangeFailure, (state, { error }): ServiceDetailState => ({
    ...state,
    metricsRange: {
      ...state.metricsRange,
      status: 'failed',
      error,
    },
  })),
);

export const selectServiceDetailState = createFeatureSelector<ServiceDetailState>('serviceDetail');
