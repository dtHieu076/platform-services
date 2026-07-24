import { Injectable, inject } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { TenantsService } from '../services/tenants.service';
import { TenantActions } from './tenants.actions';
import { catchError, map, mergeMap, of } from 'rxjs';

@Injectable()
export class TenantsEffects {
  private actions$ = inject(Actions);
  private tenantsService = inject(TenantsService);

  loadTenants$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TenantActions.loadTenants),
      mergeMap(() =>
        this.tenantsService.getTenants().pipe(
          map(tenants => TenantActions.loadTenantsSuccess({ tenants })),
          catchError(err => of(TenantActions.loadTenantsFailure({ error: err.message || 'Failed to load tenants' })))
        )
      )
    )
  );

  createTenant$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TenantActions.createTenant),
      mergeMap(({ tenantCode, name, description, requestRateLimitPerMin, maxConcurrentJobs, maxJobsPerDay, s3Bucket }) =>
        this.tenantsService.create(tenantCode, name, description, requestRateLimitPerMin, maxConcurrentJobs, maxJobsPerDay, s3Bucket).pipe(
          map(tenant => TenantActions.createTenantSuccess({ tenant })),
          catchError(err => of(TenantActions.createTenantFailure({ error: err.message || 'Create tenant failed' })))
        )
      )
    )
  );

  updateStatus$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TenantActions.updateStatus),
      mergeMap(({ tenantId, status, reason }) =>
        this.tenantsService.updateStatus(tenantId, status, reason).pipe(
          map(tenant => TenantActions.updateStatusSuccess({ tenant })),
          catchError(err => of(TenantActions.updateStatusFailure({ error: err.message || 'Update status failed' })))
        )
      )
    )
  );
}
