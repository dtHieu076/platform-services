import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { ServiceDetailActions } from './service-detail.action';
import { IntegrationService } from '../../../../core/api';

@Injectable()
export class ServiceDetailEffects {
  constructor(
    private actions$: Actions,
    private integrationService: IntegrationService,
  ) {}

  loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadDetail),
      switchMap(({ id, statsFrom, statsTo }) =>
        this.integrationService.getById2('dev', statsFrom, statsTo).pipe(
          map((response) => ServiceDetailActions.loadDetailSuccess({ response: response.data! })),
          catchError((error) => of(ServiceDetailActions.loadDetailFailure({ error }))),
        ),
      ),
    ),
  );

  issueCredential$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.issueCredential),
      switchMap(({ id, credentialType, expiresInDays, revokeExisting }) =>
        this.integrationService.issueCredential('dev', {
          credentialType,
          expiresInDays,
          revokeExisting
        }).pipe(
          map((response) => ServiceDetailActions.issueCredentialSuccess({ response: response.data! })),
          catchError((error) => of(ServiceDetailActions.issueCredentialFailure({ error }))),
        ),
      ),
    ),
  );

  updateTopicPermissions$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.updateTopicPermissions),
      switchMap(({ id, topicIds }) =>
        this.integrationService.updateTopicPermissions('dev', { topicIds }).pipe(
          map((response) => ServiceDetailActions.updateTopicPermissionsSuccess({ response: response.data! })),
          catchError((error) => of(ServiceDetailActions.updateTopicPermissionsFailure({ error }))),
        ),
      ),
    ),
  );

  healthCheck$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.healthCheck),
      switchMap(({ id }) =>
        this.integrationService.healthCheck('dev').pipe(
          map((response) => ServiceDetailActions.healthCheckSuccess({ response: response.data! })),
          catchError((error) => of(ServiceDetailActions.healthCheckFailure({ error }))),
        ),
      ),
    ),
  );

  updateService$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.updateService),
      switchMap(({ id, request }) =>
        this.integrationService.update3('dev', request).pipe(
          map((response) => ServiceDetailActions.updateServiceSuccess({ response: response.data! })),
          catchError((error) => of(ServiceDetailActions.updateServiceFailure({ error }))),
        ),
      ),
    ),
  );
}
