import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { ServiceDetailActions } from './service-detail.action';
import { IntegrationService } from '../../../../core/api';
import { EnvContextService } from '../../../../core/context/env-context.service';

@Injectable()
export class ServiceDetailEffects {
  private readonly actions$ = inject(Actions);
  private readonly integrationService = inject(IntegrationService);
  private readonly env = inject(EnvContextService);

  loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadDetail),
      switchMap(({ id, statsFrom, statsTo }) =>
        this.integrationService.getById2(
          this.env.current(),
          id,
          statsFrom,
          statsTo,
          'body',
          false,
          { httpHeaderAccept: 'application/json' as any }
        ).pipe(
          map((res) => ServiceDetailActions.loadDetailSuccess({ serviceId: id, response: res.data! })),
          catchError((error) => of(ServiceDetailActions.loadDetailFailure({ error })))
        )
      )
    )
  );

  issueCredential$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.issueCredential),
      switchMap(({ id, request }) =>
        this.integrationService.issueCredential(
          this.env.current(),
          id,
          request,
          'body',
          false,
          { httpHeaderAccept: 'application/json' as any }
        ).pipe(
          map((res) => ServiceDetailActions.issueCredentialSuccess({ serviceId: id, response: res.data! })),
          catchError((error) => of(ServiceDetailActions.issueCredentialFailure({ error })))
        )
      )
    )
  );

  // P0 – Signature khớp, truyền reason vào body
  revokeCredential$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.revokeCredential),
      switchMap(({ id, credId, reason }) =>
        this.integrationService.revokeCredential(this.env.current(), id, credId).pipe(
          map(() => ServiceDetailActions.revokeCredentialSuccess({ serviceId: id, credId })),
          catchError((error) => of(ServiceDetailActions.revokeCredentialFailure({ error })))
        )
      )
    )
  );

  updateTopicPermissions$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.updateTopicPermissions),
      switchMap(({ id, request }) =>
        this.integrationService.updateTopicPermissions(
          this.env.current(),
          id,
          request,
          'body',
          false,
          { httpHeaderAccept: 'application/json' as any }
        ).pipe(
          map((res) => ServiceDetailActions.updateTopicPermissionsSuccess({ serviceId: id, response: res.data! })),
          catchError((error) => of(ServiceDetailActions.updateTopicPermissionsFailure({ error })))
        )
      )
    )
  );

  updateProcessPermissions$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.updateProcessPermissions),
      switchMap(({ id, request }) =>
        this.integrationService.updateProcessPermissions(this.env.current(), id, request).pipe(
          map((res) => ServiceDetailActions.updateProcessPermissionsSuccess({ serviceId: id, response: res.data })),
          catchError((error) => of(ServiceDetailActions.updateProcessPermissionsFailure({ error })))
        )
      )
    )
  );

  healthCheck$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.healthCheck),
      switchMap(({ id }) =>
        this.integrationService.healthCheck(this.env.current(), id).pipe(
          map((res) => ServiceDetailActions.healthCheckSuccess({ serviceId: id, response: res.data! })),
          catchError((error) => of(ServiceDetailActions.healthCheckFailure({ error })))
        )
      )
    )
  );

  updateService$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.updateService),
      switchMap(({ id, request }) =>
        this.integrationService.update3(
          this.env.current(),
          id,
          request,
          'body',
          false,
          { httpHeaderAccept: 'application/json' as any }
        ).pipe(
          map((res) => ServiceDetailActions.updateServiceSuccess({ serviceId: id, response: res.data! })),
          catchError((error) => of(ServiceDetailActions.updateServiceFailure({ error })))
        )
      )
    )
  );

  suspendService$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.suspendService),
      switchMap(({ id, reason }) =>
        this.integrationService.suspendService(this.env.current(), id, { reason }).pipe(
          map((res) => ServiceDetailActions.suspendServiceSuccess({ serviceId: id, response: res.data! })),
          catchError((error) => of(ServiceDetailActions.suspendServiceFailure({ error })))
        )
      )
    )
  );

  activateService$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.activateService),
      switchMap(({ id }) =>
        this.integrationService.activateService(this.env.current(), id).pipe(
          map((res) => ServiceDetailActions.activateServiceSuccess({ serviceId: id, response: res.data! })),
          catchError((error) => of(ServiceDetailActions.activateServiceFailure({ error })))
        )
      )
    )
  );

  // P1 – Unregister (US-051)
  unregisterService$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.unregisterService),
      switchMap(({ id, reason, confirmId }) =>
        this.integrationService.unregisterService(this.env.current(), id).pipe(
          map(() => ServiceDetailActions.unregisterServiceSuccess({ id })),
          catchError((error) => of(ServiceDetailActions.unregisterServiceFailure({ error })))
        )
      )
    )
  );

  // P0 – Refresh từ payload, BỎ localStorage
  refreshAfterMutation$ = createEffect(() =>
    this.actions$.pipe(
      ofType(
        ServiceDetailActions.issueCredentialSuccess,
        ServiceDetailActions.revokeCredentialSuccess,
        ServiceDetailActions.updateTopicPermissionsSuccess,
        ServiceDetailActions.updateProcessPermissionsSuccess,
        ServiceDetailActions.updateServiceSuccess,
        ServiceDetailActions.suspendServiceSuccess,
        ServiceDetailActions.activateServiceSuccess
      ),
      map(({ serviceId }) => ServiceDetailActions.loadDetail({ id: serviceId }))
    )
  );
}