import { createActionGroup, emptyProps, props } from '@ngrx/store';
import {
  ServiceDetailResponse,
  ServiceResponse,
  IssueCredentialRequest,
  CredentialResponse,
  UpdateTopicPermissionsRequest,
  UpdateProcessPermissionsRequest,
  UpdateServiceRequest,
  HealthCheckResponse,
  WorkerResponse
} from '../../../../core/api';

export const ServiceDetailActions = createActionGroup({
  source: 'ServiceDetail',
  events: {
    // Load detail
    'Load Detail': props<{ id: string; statsFrom?: string; statsTo?: string }>(),
    'Load Detail Success': props<{ serviceId: string; response: ServiceDetailResponse }>(),
    'Load Detail Failure': props<{ error: any }>(),

    // Load workers
    'Load Workers For Service': props<{ serviceId: string }>(),
    'Load Workers For Service Success': props<{ workers: WorkerResponse[] }>(),
    'Load Workers For Service Failure': props<{ error: any }>(),

    // Issue credential
    'Issue Credential': props<{ id: string; request: IssueCredentialRequest }>(),
    'Issue Credential Success': props<{ serviceId: string; response: CredentialResponse }>(),
    'Issue Credential Failure': props<{ error: any }>(),

    // Revoke credential (P0 – aligned với REST path)
    'Revoke Credential': props<{ id: string; credId: string; reason: string }>(),
    'Revoke Credential Success': props<{ serviceId: string; credId: string }>(),
    'Revoke Credential Failure': props<{ error: any }>(),

    // Topic permissions
    'Update Topic Permissions': props<{ id: string; request: UpdateTopicPermissionsRequest }>(),
    'Update Topic Permissions Success': props<{ serviceId: string; response: any }>(),
    'Update Topic Permissions Failure': props<{ error: any }>(),

    // Process permissions
    'Update Process Permissions': props<{ id: string; request: UpdateProcessPermissionsRequest }>(),
    'Update Process Permissions Success': props<{ serviceId: string; response: any }>(),
    'Update Process Permissions Failure': props<{ error: any }>(),

    // Health check
    'Health Check': props<{ id: string }>(),
    'Health Check Success': props<{ serviceId: string; response: HealthCheckResponse }>(),
    'Health Check Failure': props<{ error: any }>(),

    // Update service
    'Update Service': props<{ id: string; request: UpdateServiceRequest }>(),
    'Update Service Success': props<{ serviceId: string; response: ServiceResponse }>(),
    'Update Service Failure': props<{ error: any }>(),

    // Suspend
    'Suspend Service': props<{ id: string; reason: string }>(),
    'Suspend Service Success': props<{ serviceId: string; response: ServiceResponse }>(),
    'Suspend Service Failure': props<{ error: any }>(),

    // Activate
    'Activate Service': props<{ id: string }>(),
    'Activate Service Success': props<{ serviceId: string; response: ServiceResponse }>(),
    'Activate Service Failure': props<{ error: any }>(),

    // P1 – Unregister (US-051)
    'Unregister Service': props<{ id: string; reason: string; confirmId: string }>(),
    'Unregister Service Success': props<{ id: string }>(),
    'Unregister Service Failure': props<{ error: any }>(),

    'Reset': emptyProps(),
  },
});