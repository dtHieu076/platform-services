import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ServiceDetailResponse } from '../../../../core/api';

export const ServiceDetailActions = createActionGroup({
  source: 'ServiceDetail',
  events: {
    'Load Detail': props<{ id: string; statsFrom?: string; statsTo?: string }>(),
    'Load Detail Success': props<{ response: ServiceDetailResponse }>(),
    'Load Detail Failure': props<{ error: any }>(),
    'Issue Credential': props<{ id: string; credentialType: string; expiresInDays?: number; revokeExisting?: boolean }>(),
    'Issue Credential Success': props<{ response: any }>(),
    'Issue Credential Failure': props<{ error: any }>(),
    'Update Topic Permissions': props<{ id: string; topicIds: string[] }>(),
    'Update Topic Permissions Success': props<{ response: any }>(),
    'Update Topic Permissions Failure': props<{ error: any }>(),
    'Health Check': props<{ id: string }>(),
    'Health Check Success': props<{ response: any }>(),
    'Health Check Failure': props<{ error: any }>(),
    'Update Service': props<{ id: string; request: any }>(),
    'Update Service Success': props<{ response: any }>(),
    'Update Service Failure': props<{ error: any }>(),
    'Reset': emptyProps(),
  },
});
