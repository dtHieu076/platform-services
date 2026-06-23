import { createFeature, createReducer, on } from '@ngrx/store';
import { SharePermissionsActions } from './share-permissions.actions';
import { initialSharePermissionsState } from '../types/share-permissions.state';

export const sharePermissionsFeature = createFeature({
  name: 'sharePermissions',
  reducer: createReducer(
    initialSharePermissionsState,
    on(SharePermissionsActions.loadPermissions, (state) => ({ ...state, status: 'loading' as const })),
    on(SharePermissionsActions.loadPermissionsSuccess, (state, { permissions }) => ({ ...state, status: 'success' as const, permissions })),
    on(SharePermissionsActions.loadPermissionsFailure, (state, { error }) => ({ ...state, status: 'error' as const, error })),
    on(SharePermissionsActions.grantPermissionSuccess, (state, { permission }) => ({
      ...state,
      permissions: [permission, ...state.permissions]
    }))
  )
});
