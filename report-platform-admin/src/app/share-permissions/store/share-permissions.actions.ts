import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { SharePermission } from '../../shared/types/share-permission.model';

export const SharePermissionsActions = createActionGroup({
  source: 'Share Permissions',
  events: {
    'Load Permissions': emptyProps(),
    'Load Permissions Success': props<{ permissions: SharePermission[] }>(),
    'Load Permissions Failure': props<{ error: string }>(),
    'Grant Permission': props<{ ownerTenantId: string; targetTenantId: string; reportCode: string; expiresAt?: string }>(),
    'Grant Permission Success': props<{ permission: SharePermission }>(),
    'Grant Permission Failure': props<{ error: string }>()
  }
});
