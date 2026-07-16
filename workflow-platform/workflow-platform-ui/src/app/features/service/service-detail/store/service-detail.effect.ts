import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { ServiceDetailActions } from './service-detail.action';
import { IntegrationService } from '../../../../core/api';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { WorkerFacade } from '../../data-access/worker.facade';

@Injectable()
export class ServiceDetailEffects {
  private readonly actions$ = inject(Actions);
  private readonly integrationService = inject(IntegrationService);
  private readonly env = inject(EnvContextService);
  private readonly workerFacade = inject(WorkerFacade);   // ← THÊM MỚI

  loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadDetail),
      switchMap(({ id, statsFrom, statsTo }) =>
        this.integrationService.integrationGetById(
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

  loadWorkersForService$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadWorkersForService),
      switchMap(({ serviceId }) =>
        this.workerFacade.listByService(serviceId).pipe(
          map((res: any) => ServiceDetailActions.loadWorkersForServiceSuccess({
            workers: res.data || []
          })),
          catchError((error) => of(ServiceDetailActions.loadWorkersForServiceFailure({ error })))
        )
      )
    )
  );

  issueCredential$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.issueCredential),
      switchMap(({ id, request }) =>
        this.integrationService.integrationIssueCredential(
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

  revokeCredential$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.revokeCredential),
      switchMap(({ id, credId, reason }) =>
        this.integrationService.integrationRevokeCredential(this.env.current(), id, credId).pipe(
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
        this.integrationService.integrationUpdateTopicPermissions(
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
        this.integrationService.integrationUpdateProcessPermissions(this.env.current(), id, request).pipe(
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
        this.integrationService.integrationHealthCheck(this.env.current(), id).pipe(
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
        this.integrationService.integrationUpdate(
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
        this.integrationService.integrationSuspendService(this.env.current(), id, { reason }).pipe(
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
        this.integrationService.integrationActivateService(this.env.current(), id).pipe(
          map((res) => ServiceDetailActions.activateServiceSuccess({ serviceId: id, response: res.data! })),
          catchError((error) => of(ServiceDetailActions.activateServiceFailure({ error })))
        )
      )
    )
  );

  unregisterService$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.unregisterService),
      switchMap(({ id, reason, confirmId }) =>
        this.integrationService.integrationUnregisterService(this.env.current(), id).pipe(
          map(() => ServiceDetailActions.unregisterServiceSuccess({ id })),
          catchError((error) => of(ServiceDetailActions.unregisterServiceFailure({ error })))
        )
      )
    )
  );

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