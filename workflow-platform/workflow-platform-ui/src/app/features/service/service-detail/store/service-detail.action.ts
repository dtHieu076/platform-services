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
  WorkerResponse
} from '../../models';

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
    'Update Process Permissions': props<{ id: string; request: UpdateProcessPermissionsRequest }>(),
    'Update Process Permissions Success': props<{ serviceId: string; response: Record<string, unknown> }>(),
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
    'Reset': emptyProps()
  }
});
