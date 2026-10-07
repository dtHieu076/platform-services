import { normalizeApiError } from '../../../../core/http/http-error.util';
import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, filter, map, switchMap, tap, withLatestFrom } from 'rxjs/operators';
import { ProcessDefinitionDetailActions } from './process-definition-detail.action';
import { ProcessDefinitionService } from '../../services/process-definition.service';
import { ProcessDefinitionDetailState } from '../types/process-definition-detail.state';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { ToastService } from '../../../../share/ui/toast/toast.service';

@Injectable()
export class ProcessDefinitionDetailEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(ProcessDefinitionService);
  private readonly store = inject(Store);
  private readonly env = inject(EnvContextService);
  private readonly toast = inject(ToastService);

  // Map action to contextual message
  private readonly SUCCESS_MESSAGES: Record<string, string> = {
    [ProcessDefinitionDetailActions.activateSuccess.type]: 'Đã kích hoạt lại quy trình',
    [ProcessDefinitionDetailActions.archiveSuccess.type]: 'Đã lưu trữ quy trình',
    [ProcessDefinitionDetailActions.unarchiveSuccess.type]: 'Đã khôi phục quy trình',
    [ProcessDefinitionDetailActions.changeOwnerSuccess.type]: 'Đã chuyển team quản lý',
    [ProcessDefinitionDetailActions.updateMetadataSuccess.type]: 'Đã cập nhật metadata',
  };

  loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.loadDetail),
      switchMap(({ id }) =>
        this.api
          .processDefinitionGetById(this.env.current(), id, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((r) => ProcessDefinitionDetailActions.loadDetailSuccess({ response: r.data! })),
            catchError((error) =>
              of(ProcessDefinitionDetailActions.loadDetailFailure({ error: normalizeApiError(error) })),
            ),
          ),
      ),
    ),
  );

  refreshDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.refreshDetail),
      withLatestFrom(this.store.select((s: any) => s.processDefinitionDetail as ProcessDefinitionDetailState)),
      filter(([_, state]) => !!state.lastLoadParams),
      map(([_, state]) => ProcessDefinitionDetailActions.loadDetail(state.lastLoadParams!)),
    ),
  );

  loadVersionXml$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.loadVersionXml),
      switchMap(({ id, versionNumber }) =>
        this.api
          .processDefinitionGetVersion(this.env.current(), id, versionNumber, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((r) =>
              ProcessDefinitionDetailActions.loadVersionXmlSuccess({
                versionNumber,
                bpmnXml: r.data?.bpmnContent ?? '',
              }),
            ),
            catchError((error) =>
              of(ProcessDefinitionDetailActions.loadVersionXmlFailure({ error: normalizeApiError(error) })),
            ),
          ),
      ),
    ),
  );

  // Auto-load BPMN XML of the latest version when detail loading completes (US-003 Scenario 1)
  loadLatestVersionXmlOnDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.loadDetailSuccess),
      filter(({ response }) => response.latestVersion != null && response.id != null),
      map(({ response }) =>
        ProcessDefinitionDetailActions.loadVersionXml({
          id: response.id!,
          versionNumber: response.latestVersion!,
        }),
      ),
    ),
  );

  loadReferencedTopics$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.loadReferencedTopics),
      switchMap(({ id }) =>
        this.api
          .processDefinitionListReferencedTopics(this.env.current(), id, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((r) => ProcessDefinitionDetailActions.loadReferencedTopicsSuccess({ response: r.data! })),
            catchError((error) =>
              of(ProcessDefinitionDetailActions.loadReferencedTopicsFailure({ error: normalizeApiError(error) })),
            ),
          ),
      ),
    ),
  );

  suspend$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.suspend),
      switchMap(({ id, request }) =>
        this.api
          .processDefinitionSuspend(this.env.current(), id, request, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((r) => ProcessDefinitionDetailActions.suspendSuccess({ response: r.data! })),
            catchError((error) =>
              of(ProcessDefinitionDetailActions.suspendFailure({ error: normalizeApiError(error) })),
            ),
          ),
      ),
    ),
  );

  activate$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.activate),
      switchMap(({ id }) =>
        this.api
          .processDefinitionActivate(this.env.current(), id, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((r) => ProcessDefinitionDetailActions.activateSuccess({ response: r.data! })),
            catchError((error) =>
              of(ProcessDefinitionDetailActions.activateFailure({ error: normalizeApiError(error) })),
            ),
          ),
      ),
    ),
  );

  archive$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.archive),
      switchMap(({ id, request }) =>
        this.api
          .processDefinitionArchive(this.env.current(), id, request, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((r) => ProcessDefinitionDetailActions.archiveSuccess({ response: r.data! })),
            catchError((error) =>
              of(ProcessDefinitionDetailActions.archiveFailure({ error: normalizeApiError(error) })),
            ),
          ),
      ),
    ),
  );

  unarchive$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.unarchive),
      switchMap(({ id, request }) =>
        this.api
          .processDefinitionUnarchive(this.env.current(), id, request, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((r) => ProcessDefinitionDetailActions.unarchiveSuccess({ response: r.data! })),
            catchError((error) =>
              of(ProcessDefinitionDetailActions.unarchiveFailure({ error: normalizeApiError(error) })),
            ),
          ),
      ),
    ),
  );

  changeOwner$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.changeOwner),
      switchMap(({ id, request }) =>
        this.api
          .processDefinitionChangeOwner(this.env.current(), id, request, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((r) => ProcessDefinitionDetailActions.changeOwnerSuccess({ response: r.data! })),
            catchError((error) =>
              of(ProcessDefinitionDetailActions.changeOwnerFailure({ error: normalizeApiError(error) })),
            ),
          ),
      ),
    ),
  );

  loadDiff$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.loadDiff),
      switchMap(({ id, fromVersion, toVersion }) =>
        this.api
          .processDefinitionDiffVersions(this.env.current(), id, fromVersion, toVersion, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((r) => ProcessDefinitionDetailActions.loadDiffSuccess({ response: r.data! })),
            catchError((error) =>
              of(ProcessDefinitionDetailActions.loadDiffFailure({ error: normalizeApiError(error) })),
            ),
          ),
      ),
    ),
  );

  migrate$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.migrateInstances),
      switchMap(({ id, request }) =>
        this.api
          .processDefinitionMigrate(this.env.current(), id, request, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((r) => ProcessDefinitionDetailActions.migrateInstancesSuccess({ response: r.data! })),
            catchError((error) =>
              of(ProcessDefinitionDetailActions.migrateInstancesFailure({ error: normalizeApiError(error) })),
            ),
          ),
      ),
    ),
  );

  updateMetadata$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.updateMetadata),
      switchMap(({ id, request }) =>
        this.api
          .processDefinitionUpdateMetadata(this.env.current(), id, request, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((r) => ProcessDefinitionDetailActions.updateMetadataSuccess({ response: r.data! })),
            catchError((error) =>
              of(ProcessDefinitionDetailActions.updateMetadataFailure({ error: normalizeApiError(error) })),
            ),
          ),
      ),
    ),
  );

  autoRefresh$ = createEffect(() =>
    this.actions$.pipe(
      ofType(
        ProcessDefinitionDetailActions.suspendSuccess,
        ProcessDefinitionDetailActions.activateSuccess,
        ProcessDefinitionDetailActions.archiveSuccess,
        ProcessDefinitionDetailActions.unarchiveSuccess,
        ProcessDefinitionDetailActions.changeOwnerSuccess,
        ProcessDefinitionDetailActions.updateMetadataSuccess,
      ),
      map(() => ProcessDefinitionDetailActions.refreshDetail()),
    ),
  );

  // Suspend action has its own toast due to suspendedInstanceCount dependency (GAP-04)
  toastSuspendSuccess$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(ProcessDefinitionDetailActions.suspendSuccess),
        tap(({ response }) => {
          const count = response.suspendedInstanceCount ?? 0;
          this.toast.success(
            count > 0 ? `Đã tạm ngưng quy trình và ${count} instance đang chạy` : 'Đã tạm ngưng quy trình',
          );
        }),
      ),
    { dispatch: false },
  );

  // Toast notifications for other successful actions
  toastOtherSuccess$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(
          ProcessDefinitionDetailActions.activateSuccess,
          ProcessDefinitionDetailActions.archiveSuccess,
          ProcessDefinitionDetailActions.unarchiveSuccess,
          ProcessDefinitionDetailActions.changeOwnerSuccess,
          ProcessDefinitionDetailActions.updateMetadataSuccess,
        ),
        tap((action) => {
          const msg = this.SUCCESS_MESSAGES[action.type] ?? 'Thao tác thành công';
          this.toast.success(msg);
        }),
      ),
    { dispatch: false },
  );

  // Toast notifications for failed actions syncing errors from backend
  toastFailure$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(
          ProcessDefinitionDetailActions.suspendFailure,
          ProcessDefinitionDetailActions.activateFailure,
          ProcessDefinitionDetailActions.archiveFailure,
          ProcessDefinitionDetailActions.unarchiveFailure,
          ProcessDefinitionDetailActions.changeOwnerFailure,
          ProcessDefinitionDetailActions.updateMetadataFailure,
          ProcessDefinitionDetailActions.migrateInstancesFailure,
        ),
        tap(({ error }) => {
          const msg = error?.message || 'Thao tác thất bại';
          this.toast.error(msg);
        }),
      ),
    { dispatch: false },
  );
}
