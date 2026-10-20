import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { from, of } from 'rxjs';
import { catchError, filter, map, switchMap, tap } from 'rxjs/operators';
import { normalizeApiError } from '../../../../core/http/http-error.util';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { ToastService } from '../../../../share/ui/toast/toast.service';
import { IntegrationService } from '../../../service/services/integration.service';
import { AssignableServiceOption, AssignableServiceStatus, AssignableWebhookOption } from '../../models';
import { ServiceLookupResponse } from '../../../service/models';
import { ProcessDefinitionService } from '../../services/process-definition.service';
import { ProcessDefinitionDeployFormActions } from './process-definition-deploy-form.action';
import { InboundWebhookService } from '../../../inbound-webhook/services/inbound-webhook.service';

function isAssignableService(service: ServiceLookupResponse): service is ServiceLookupResponse & {
  status: AssignableServiceStatus;
} {
  return service.status === 'active' || service.status === 'inactive';
}

@Injectable()
export class ProcessDefinitionDeployFormEffects {
  private readonly actions$ = inject(Actions);
  private readonly processDefinitionApi = inject(ProcessDefinitionService);
  private readonly integrationApi = inject(IntegrationService);
  private readonly env = inject(EnvContextService);
  private readonly toast = inject(ToastService);
  private readonly inboundWebhookApi = inject(InboundWebhookService);

  readonly validate$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.validate),

      switchMap(({ file }) =>
        from(file.text()).pipe(
          switchMap((bpmnContent) =>
            this.processDefinitionApi.processDefinitionValidate(this.env.current(), {
              bpmnContent,
              fileName: file.name,
            }),
          ),

          map((response) =>
            ProcessDefinitionDeployFormActions.validateSuccess({
              response: response.data!,
            }),
          ),

          catchError((error) =>
            of(
              ProcessDefinitionDeployFormActions.validateFailure({
                error: normalizeApiError(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  // Chỉ tải Service khi: BPMN hợp lệ và có ít nhất một Service Task.
  readonly loadServicesAfterValidation$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.validateSuccess),

      filter(({ response }) => response.valid && response.serviceTasks.length > 0),

      map(() => ProcessDefinitionDeployFormActions.loadAssignableServices()),
    ),
  );

  readonly loadAssignableServices$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.loadAssignableServices),

      switchMap(() =>
        this.integrationApi.integrationLookupServices(this.env.current(), undefined, 100).pipe(
          map((response) => {
            const services: AssignableServiceOption[] = (response.data ?? [])
              .filter(isAssignableService)
              .map((service): AssignableServiceOption => ({
                id: service.id,

                name: service.name,

                displayName: service.displayName.trim() || service.name,

                status: service.status,

                connectionStatus: service.connectionStatus,
              }));

            return ProcessDefinitionDeployFormActions.loadAssignableServicesSuccess({ services });
          }),

          catchError((error) =>
            of(
              ProcessDefinitionDeployFormActions.loadAssignableServicesFailure({
                error: normalizeApiError(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  readonly deploy$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.deploy),

      switchMap(({ file, request }) =>
        this.processDefinitionApi
          .processDefinitionDeploy(this.env.current(), file, request, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((response) =>
              ProcessDefinitionDeployFormActions.deploySuccess({
                response: response.data!,
              }),
            ),

            catchError((error) =>
              of(
                ProcessDefinitionDeployFormActions.deployFailure({
                  error: normalizeApiError(error),
                }),
              ),
            ),
          ),
      ),
    ),
  );

  readonly deployNewVersion$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.deployNewVersion),

      switchMap(({ file, request, migrationPolicy }) =>
        // request đã là contract hoàn chỉnh. Không merge policy lowercase tại Effect.
        this.processDefinitionApi
          .processDefinitionDeploy(this.env.current(), file, request, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((response) =>
              ProcessDefinitionDeployFormActions.deployNewVersionSuccess({
                response: response.data!,
                migrationPolicy,
              }),
            ),

            catchError((error) =>
              of(
                ProcessDefinitionDeployFormActions.deployNewVersionFailure({
                  error: normalizeApiError(error),
                }),
              ),
            ),
          ),
      ),
    ),
  );

  readonly loadPreflightCheck$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.loadPreflightCheck),

      switchMap(({ id, file, targetVersion }) =>
        this.processDefinitionApi
          .processDefinitionMigratePreflight(this.env.current(), id, file, { targetVersion }, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((response) =>
              ProcessDefinitionDeployFormActions.loadPreflightCheckSuccess({
                response: response.data!,
              }),
            ),

            catchError((error) =>
              of(
                ProcessDefinitionDeployFormActions.loadPreflightCheckFailure({
                  error: normalizeApiError(error),
                }),
              ),
            ),
          ),
      ),
    ),
  );

  readonly loadParentProcess$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.loadParentProcess),

      switchMap(({ id }) =>
        this.processDefinitionApi
          .processDefinitionGetById(this.env.current(), id, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((response) =>
              ProcessDefinitionDeployFormActions.loadParentProcessSuccess({
                response: response.data!,
              }),
            ),

            catchError((error) =>
              of(
                ProcessDefinitionDeployFormActions.loadParentProcessFailure({
                  error: normalizeApiError(error),
                }),
              ),
            ),
          ),
      ),
    ),
  );

  readonly toastDeploySuccess$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(
          ProcessDefinitionDeployFormActions.deploySuccess,

          ProcessDefinitionDeployFormActions.deployNewVersionSuccess,
        ),

        tap(({ response }) => {
          this.toast.success(`Triển khai thành công phiên bản v${response.latestVersion}`);
        }),
      ),
    {
      dispatch: false,
    },
  );

  readonly toastFailure$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(
          ProcessDefinitionDeployFormActions.deployFailure,
          ProcessDefinitionDeployFormActions.deployNewVersionFailure,
          ProcessDefinitionDeployFormActions.validateFailure,
          ProcessDefinitionDeployFormActions.loadPreflightCheckFailure,
          ProcessDefinitionDeployFormActions.loadAssignableServicesFailure,
        ),

        tap(({ error }) => {
          this.toast.error(error.message || 'Tác vụ thất bại');
        }),
      ),
    { dispatch: false },
  );

  // ============================================================
  // Webhook lookup
  // ============================================================
  readonly loadAssignableWebhooks$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.loadAssignableWebhooks),
      switchMap(() =>
        this.inboundWebhookApi.list({ page: 1, pageSize: 200, enabled: true }).pipe(
          map((response) => {
            const webhooks: AssignableWebhookOption[] = (response.data?.items ?? [])
              .filter((w) => w.actionType === 'correlate_message' || w.actionType === 'start_process')
              .map((w): AssignableWebhookOption => ({
                id: w.id,
                name: w.name,
                provider: w.provider,
                targetMessageName: w.targetMessageName,
                publicUrl: w.publicUrl,
                actionType: w.actionType,
                enabled: w.enabled,
              }));

            return ProcessDefinitionDeployFormActions.loadAssignableWebhooksSuccess({
              webhooks,
            });
          }),
          catchError((error) =>
            of(
              ProcessDefinitionDeployFormActions.loadAssignableWebhooksFailure({
                error: normalizeApiError(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  // Trigger load webhook khi validate thành công VÀ có message events
  readonly loadWebhooksAfterValidation$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.validateSuccess),
      filter(({ response }) => response.valid && (response.messageEvents?.length ?? 0) > 0),
      map(() => ProcessDefinitionDeployFormActions.loadAssignableWebhooks()),
    ),
  );
}
