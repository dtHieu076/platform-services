import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { Tenant, TenantStatus } from '../../shared/types/tenant.model';

export const TenantActions = createActionGroup({
  source: 'Tenants',
  events: {
    'Load Tenants': emptyProps(),
    'Load Tenants Success': props<{ tenants: Tenant[] }>(),
    'Load Tenants Failure': props<{ error: string }>(),
    'Create Tenant': props<{ tenantCode: string; name: string; description?: string }>(),
    'Create Tenant Success': props<{ tenant: Tenant }>(),
    'Create Tenant Failure': props<{ error: string }>(),
    'Update Status': props<{ tenantId: string; status: TenantStatus; reason?: string }>(),
    'Update Status Success': props<{ tenant: Tenant }>(),
    'Update Status Failure': props<{ error: string }>()
  }
});
