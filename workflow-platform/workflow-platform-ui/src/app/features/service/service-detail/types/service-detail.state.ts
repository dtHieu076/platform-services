import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
import {
  ServiceDetailResponse,
  CredentialResponse,
  HealthCheckResponse,
  WorkerResponse,
  GroupedTopicPermissionsResponse,
  GroupedTopicPermissionsFilter,
  BulkGrantTopicPermissionsResponse,
  RecentFailureItemResponse,
  ServiceMetricsResponse,
  ServiceProcessPermissionResponse,
  ServiceLiveStatsResponse,
} from '../../models';
import { ServiceDetailTab } from '../store/service-detail.action';
import { initialMetricsRangeState, MetricsRangeState } from './metrics-range.interface';

// ============================================================================
// Sub-slice — Grouped topic permissions (split view + bulk grant)
// ============================================================================

export interface TopicPermissionsState {
  // Load grouped view
  status: OperationStatus;
  data: GroupedTopicPermissionsResponse | null;
  error: ApplicationError | null;

  // Filter (search server-side, worker client-side)
  filter: GroupedTopicPermissionsFilter;

  // Selection cho bulk grant
  selectedTopicIds: string[];

  // Bulk grant
  grantStatus: OperationStatus;
  grantResult: BulkGrantTopicPermissionsResponse | null;
  grantError: ApplicationError | null;
}

export const initialTopicPermissionsState: TopicPermissionsState = {
  status: 'idle',
  data: null,
  error: null,
  filter: {},
  selectedTopicIds: [],
  grantStatus: 'idle',
  grantResult: null,
  grantError: null,
};

export interface RecentFailuresState {
  status: OperationStatus;
  items: RecentFailureItemResponse[];
  error: ApplicationError | null;
}

export interface ServiceMetricsState {
  status: OperationStatus;
  items: ServiceMetricsResponse[];
  error: ApplicationError | null;
}

export interface ProcessPermissionsState {
  status: OperationStatus;
  items: ServiceProcessPermissionResponse[];
  error: ApplicationError | null;
}

export interface LiveStatsState {
  status: OperationStatus;
  data: ServiceLiveStatsResponse | null;
  error: ApplicationError | null;
  selectedWorkerId: string | null;
  layoutOverride: 'hierarchical' | 'grid' | null;
  highlightedTopic: string | null;
}

export const initialLiveStatsState: LiveStatsState = {
  status: 'idle',
  data: null,
  error: null,
  selectedWorkerId: null,
  layoutOverride: null,
  highlightedTopic: null,
};

// ============================================================================
// Root state
// ============================================================================

export interface ServiceDetailState {
  status: OperationStatus;
  detail: ServiceDetailResponse | null;
  error: ApplicationError | null;
  actionStatus: OperationStatus;
  actionError: ApplicationError | null;
  credential: CredentialResponse | null;
  healthCheckResult: HealthCheckResponse | null;

  // Sidebar data (giữ nguyên — sidebar phải vẫn dùng)
  activeWorkers: WorkerResponse[];
  workersStatus: OperationStatus;
  workersError: ApplicationError | null;

  lockedJobs: unknown[];
  healthCheckHistory: unknown[];

  // Slice mới — split view quyền topic
  topicPermissions: TopicPermissionsState;

  activeTab: ServiceDetailTab;
  recentFailures: RecentFailuresState;
  metrics: ServiceMetricsState;
  processPermissions: ProcessPermissionsState;
  liveStats: LiveStatsState;
  metricsRange: MetricsRangeState;
}

export const initialServiceDetailState: ServiceDetailState = {
  status: 'idle',
  detail: null,
  error: null,
  actionStatus: 'idle',
  actionError: null,
  credential: null,
  healthCheckResult: null,

  activeWorkers: [],
  workersStatus: 'idle',
  workersError: null,

  lockedJobs: [],
  healthCheckHistory: [],

  topicPermissions: initialTopicPermissionsState,

  activeTab: 'operations',
  recentFailures: { status: 'idle', items: [], error: null },
  metrics: { status: 'idle', items: [], error: null },
  processPermissions: { status: 'idle', items: [], error: null },
  liveStats: initialLiveStatsState,
  metricsRange: initialMetricsRangeState,
};
