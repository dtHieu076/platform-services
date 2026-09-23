import { normalizeApiError } from '../../../../core/http/http-error.util';
﻿import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap, tap } from 'rxjs/operators';
import { ProcessDefinitionDeployFormActions } from './process-definition-deploy-form.action';
import { ProcessDefinitionService } from '../../services/process-definition.service';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { ToastService } from '../../../../share/ui/toast/toast.service';

@Injectable()
export class ProcessDefinitionDeployFormEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(ProcessDefinitionService);
  private readonly env = inject(EnvContextService);
  private readonly toast = inject(ToastService);

  validate$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.validate),
      switchMap(({ file }) =>
        this.api.processDefinitionValidate(
          this.env.current(),
          file,
          'body',
          false,
          { httpHeaderAccept: 'application/json' as any }
        ).pipe(
          map((r) => ProcessDefinitionDeployFormActions.validateSuccess({ response: r.data! })),
          catchError((error) => of(ProcessDefinitionDeployFormActions.validateFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  deploy$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.deploy),
      switchMap(({ file, request }) =>
        this.api.processDefinitionDeploy(
          this.env.current(),
          file,
          request, 'body',
          false,
          { httpHeaderAccept: 'application/json' as any }
        ).pipe(
          map((r) => ProcessDefinitionDeployFormActions.deploySuccess({ response: r.data! })),
          catchError((error) => of(ProcessDefinitionDeployFormActions.deployFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  deployNewVersion$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.deployNewVersion),
      switchMap(({ file, request, migrationPolicy }) => {
        const mergedRequest = { ...request, migrationPolicy };
        return this.api.processDefinitionDeploy(
          this.env.current(),
          file,
          mergedRequest, 'body',
          false,
          { httpHeaderAccept: 'application/json' as any }
        ).pipe(
          map((r) =>
            ProcessDefinitionDeployFormActions.deployNewVersionSuccess({
              response: r.data!,
              migrationPolicy,
            }),
          ),
          catchError((error) => of(ProcessDefinitionDeployFormActions.deployNewVersionFailure({ error:normalizeApiError(error)}))),
        );
      }),
    ),
  );

  loadPreflightCheck$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.loadPreflightCheck),
      switchMap(({ id, file, targetVersion }) =>
        this.api.processDefinitionMigratePreflight(
          this.env.current(),
          id,
          file,
          { targetVersion },
          'body',
          false,
          { httpHeaderAccept: 'application/json' as any }
        ).pipe(
          map((r) => ProcessDefinitionDeployFormActions.loadPreflightCheckSuccess({ response: r.data! })),
          catchError((error) => of(ProcessDefinitionDeployFormActions.loadPreflightCheckFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  loadParentProcess$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.loadParentProcess),
      switchMap(({ id }) =>
        this.api.processDefinitionGetById(
          this.env.current(),
          id,
          false,
          true,
          'body',
          false,
          { httpHeaderAccept: 'application/json' as any }
        ).pipe(
          map((r) => ProcessDefinitionDeployFormActions.loadParentProcessSuccess({ response: r.data! })),
          catchError((error) => of(ProcessDefinitionDeployFormActions.loadParentProcessFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  // Toast notification for successful deployment actions
  toastDeploySuccess$ = createEffect(() =>
    this.actions$.pipe(
      ofType(
        ProcessDefinitionDeployFormActions.deploySuccess,
        ProcessDefinitionDeployFormActions.deployNewVersionSuccess
      ),
      tap(({ response }) => {
        this.toast.success(`Triển khai thành công phiên bản v${response.versionNumber}`);
      })
    ), { dispatch: false }
  );

  // Toast notification for failed deployment or validation actions
  toastDeployFailure$ = createEffect(() =>
    this.actions$.pipe(
      ofType(
        ProcessDefinitionDeployFormActions.deployFailure,
        ProcessDefinitionDeployFormActions.deployNewVersionFailure,
        ProcessDefinitionDeployFormActions.validateFailure,
        ProcessDefinitionDeployFormActions.loadPreflightCheckFailure
      ),
      tap(({ error }) => {
        const msg = error?.message || 'Tác vụ thất bại';
        this.toast.error(msg);
      })
    ), { dispatch: false }
  );
}
