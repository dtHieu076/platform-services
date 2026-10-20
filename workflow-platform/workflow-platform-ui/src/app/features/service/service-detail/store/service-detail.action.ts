import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ApplicationError } from '../../../../core/http/http-error.util';
import {
  CredentialResponse,
  HealthCheckResponse,
  IssueCredentialRequest,
  ServiceDetailResponse,
  ServiceResponse,
  ServiceTopicPermissionResponse,
  UpdateProcessPermissionsRequest,
  UpdateServiceRequest,
  BulkGrantTopicPermissionsResponse,
  GroupedTopicPermissionsFilter,
  GroupedTopicPermissionsResponse,
  WorkerResponse,
  RecentFailureItemResponse,
  ServiceMetricsResponse,
  ServiceProcessPermissionResponse,
  ServiceLiveStatsResponse,
  MetricsPreset,
  MetricsGranularityInput,
  ServiceMetricsRangeResponse,
} from '../../models';

export type ServiceDetailTab = 'operations' | 'topic-permissions' | 'process-permissions' | 'audit-log';

export const ServiceDetailActions = createActionGroup({
  source: 'ServiceDetail',
  events: {
    'Load Detail': props<{ id: string; statsFrom?: string; statsTo?: string }>(),
    'Load Detail Success': props<{ serviceId: string; response: ServiceDetailResponse }>(),
    'Load Detail Failure': props<{ error: ApplicationError }>(),
    'Load Workers For Service': props<{ serviceId: string }>(),
    'Load Workers For Service Success': props<{ workers: WorkerResponse[] }>(),
    'Load Workers For Service Failure': props<{ error: ApplicationError }>(),
    'Issue Credential': props<{ id: string; request: IssueCredentialRequest }>(),
    'Issue Credential Success': props<{ serviceId: string; response: CredentialResponse }>(),
    'Issue Credential Failure': props<{ error: ApplicationError }>(),
    'Revoke Credential': props<{ id: string; credId: string; reason: string }>(),
    'Revoke Credential Success': props<{ serviceId: string; credId: string }>(),
    'Revoke Credential Failure': props<{ error: ApplicationError }>(),
    'Grant Topic Permission': props<{ id: string; topicId: string }>(),
    'Grant Topic Permission Success': props<{ serviceId: string; response: ServiceTopicPermissionResponse }>(),
    'Grant Topic Permission Failure': props<{ error: ApplicationError }>(),
    'Revoke Topic Permission': props<{ id: string; permissionId: string }>(),
    'Revoke Topic Permission Success': props<{ serviceId: string; permissionId: string }>(),
    'Revoke Topic Permission Failure': props<{ error: ApplicationError }>(),
    // ----------------------------------------------------------------------
    // Topic Permissions — Grouped view (split view process → topic)
    // ----------------------------------------------------------------------
    'Load Grouped Topic Permissions': props<{
      serviceId: string;
      filter: GroupedTopicPermissionsFilter;
    }>(),
    'Load Grouped Topic Permissions Success': props<{
      response: GroupedTopicPermissionsResponse;
    }>(),
    'Load Grouped Topic Permissions Failure': props<{
      error: ApplicationError;
    }>(),

    'Set Topic Permission Filter': props<{
      filter: GroupedTopicPermissionsFilter;
    }>(),

    // ----------------------------------------------------------------------
    // Topic Permissions — Selection cho bulk grant
    // ----------------------------------------------------------------------
    'Toggle Topic Selection': props<{ topicId: string }>(),
    'Select All Visible Topics': props<{ topicIds: string[] }>(),
    'Clear Topic Selection': emptyProps(),

    // ----------------------------------------------------------------------
    // Topic Permissions — Bulk grant
    // ----------------------------------------------------------------------
    'Bulk Grant Topic Permissions': props<{
      serviceId: string;
      topicIds: string[];
    }>(),
    'Bulk Grant Topic Permissions Success': props<{
      response: BulkGrantTopicPermissionsResponse;
    }>(),
    'Bulk Grant Topic Permissions Failure': props<{
      error: ApplicationError;
    }>(),

    // ======================================================================
    // Recent failures (mới)
    // ======================================================================
    'Load Recent Failures': props<{ serviceId: string; hours: number; limit: number }>(),
    'Load Recent Failures Success': props<{ items: RecentFailureItemResponse[] }>(),
    'Load Recent Failures Failure': props<{ error: ApplicationError }>(),

    // ======================================================================
    // Service metrics (mới)
    // ======================================================================
    'Load Service Metrics': props<{ serviceId: string; days: number }>(),
    'Load Service Metrics Success': props<{ items: ServiceMetricsResponse[] }>(),
    'Load Service Metrics Failure': props<{ error: ApplicationError }>(),

    // ======================================================================
    // Process permissions (mới)
    // ======================================================================
    'Load Process Permissions': props<{ serviceId: string }>(),
    'Load Process Permissions Success': props<{ items: ServiceProcessPermissionResponse[] }>(),
    'Load Process Permissions Failure': props<{ error: ApplicationError }>(),

    // ======================================================================
    // Tab navigation (mới)
    // ======================================================================
    'Set Active Tab': props<{ tab: ServiceDetailTab }>(),

    // ============================================================
    // LIVE STATS
    // ============================================================
    'Load Live Stats': props<{ serviceId: string }>(),
    'Load Live Stats Success': props<{ response: ServiceLiveStatsResponse }>(),
    'Load Live Stats Failure': props<{ error: ApplicationError }>(),

    'Start Live Stats Polling': props<{ serviceId: string; intervalMs: number }>(),
    'Stop Live Stats Polling': emptyProps(),

    'Select Live Worker': props<{ workerId: string | null }>(),
    'Set Layout Override': props<{ mode: 'hierarchical' | 'grid' | null }>(),
    'Hover Live Topic': props<{ topicName: string | null }>(),

    'Clear Bulk Grant Result': emptyProps(),

    'Update Process Permissions': props<{ id: string; request: UpdateProcessPermissionsRequest }>(),
    'Update Process Permissions Success': props<{
      serviceId: string;
      items: ServiceProcessPermissionResponse[];
    }>(),
    'Update Process Permissions Failure': props<{ error: ApplicationError }>(),

    'Health Check': props<{ id: string }>(),
    'Health Check Success': props<{ serviceId: string; response: HealthCheckResponse }>(),
    'Health Check Failure': props<{ error: ApplicationError }>(),
    'Update Service': props<{ id: string; request: UpdateServiceRequest }>(),
    'Update Service Success': props<{ serviceId: string; response: ServiceResponse }>(),
    'Update Service Failure': props<{ error: ApplicationError }>(),
    'Suspend Service': props<{ id: string; reason: string }>(),
    'Suspend Service Success': props<{ serviceId: string; response: ServiceResponse }>(),
    'Suspend Service Failure': props<{ error: ApplicationError }>(),
    'Activate Service': props<{ id: string }>(),
    'Activate Service Success': props<{ serviceId: string; response: ServiceResponse }>(),
    'Activate Service Failure': props<{ error: ApplicationError }>(),
    'Unregister Service': props<{ id: string; reason: string; confirmId: string }>(),
    'Unregister Service Success': props<{ id: string }>(),
    'Unregister Service Failure': props<{ error: ApplicationError }>(),
    // ======================================================================
    // Service metrics — Range query (Phase 2)
    // ======================================================================
    'Set Metrics Range Preset': props<{
      preset: MetricsPreset;
      from: string;
      to: string;
    }>(),
    'Set Metrics Range Custom': props<{
      from: string;
      to: string;
    }>(),
    'Set Metrics Granularity': props<{
      granularity: MetricsGranularityInput;
    }>(),
    'Toggle Metrics Compare': props<{ comparePrevious: boolean }>(),

    'Load Service Metrics Range': props<{ serviceId: string }>(),
    'Load Service Metrics Range Success': props<{
      response: ServiceMetricsRangeResponse;
    }>(),
    'Load Service Metrics Range Failure': props<{ error: ApplicationError }>(),
    Reset: emptyProps(),
  },
});
