import { Injectable, inject } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { SharePermissionsService } from '../services/share-permissions.service';
import { SharePermissionsActions } from './share-permissions.actions';
import { catchError, map, mergeMap, of } from 'rxjs';

@Injectable()
export class SharePermissionsEffects {
  private actions$ = inject(Actions);
  private shareService = inject(SharePermissionsService);

  loadPermissions$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SharePermissionsActions.loadPermissions),
      mergeMap(() =>
        this.shareService.getPermissions().pipe(
          map(permissions => SharePermissionsActions.loadPermissionsSuccess({ permissions })),
          catchError(err => of(SharePermissionsActions.loadPermissionsFailure({ error: err.message || 'Failed to resolve sharing scopes' })))
        )
      )
    )
  );

  grantPermission$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SharePermissionsActions.grantPermission),
      mergeMap(({ ownerTenantId, targetTenantId, reportCode, expiresAt }) =>
        this.shareService.grant(ownerTenantId, targetTenantId, reportCode, expiresAt).pipe(
          map(permission => SharePermissionsActions.grantPermissionSuccess({ permission })),
          catchError(err => of(SharePermissionsActions.grantPermissionFailure({ error: err.message || 'Grant permission failed' })))
        )
      )
    )
  );
}
