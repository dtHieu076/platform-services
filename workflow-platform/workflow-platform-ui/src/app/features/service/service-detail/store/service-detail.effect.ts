import { normalizeApiError } from '../../../../core/http/http-error.util';
import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of, timer } from 'rxjs';
import { catchError, filter, map, mergeMap, switchMap, takeUntil, tap, withLatestFrom } from 'rxjs/operators';
import { ServiceDetailActions } from './service-detail.action';
import { IntegrationService } from '../../services/integration.service';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { WorkerService } from '../../services/worker.service';
import { ToastService } from '../../../../share/ui/toast/toast.service';
import { selectServiceDetailState } from './service-detail.reducer';
import { WorkerStatusStore } from '../../worker-status.store';

@Injectable()
export class ServiceDetailEffects {
  private readonly actions$ = inject(Actions);
  private readonly integrationService = inject(IntegrationService);
  private readonly env = inject(EnvContextService);
  private readonly workerService = inject(WorkerService);
  private readonly store = inject(Store);
  private readonly toast = inject(ToastService);
  private readonly workerStatus = inject(WorkerStatusStore);

  loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadDetail),
      switchMap(({ id, statsFrom, statsTo }) =>
        this.integrationService
          .integrationGetById(this.env.current(), id, statsFrom, statsTo, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((res) => ServiceDetailActions.loadDetailSuccess({ serviceId: id, response: res.data! })),
            catchError((error) => of(ServiceDetailActions.loadDetailFailure({ error: normalizeApiError(error) }))),
          ),
      ),
    ),
  );

  loadWorkersForService$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadWorkersForService),
      switchMap(({ serviceId }) =>
        this.workerService.listByService(serviceId).pipe(
          map((res: any) =>
            ServiceDetailActions.loadWorkersForServiceSuccess({
              workers: res.data || [],
            }),
          ),
          catchError((error) =>
            of(ServiceDetailActions.loadWorkersForServiceFailure({ error: normalizeApiError(error) })),
          ),
        ),
      ),
    ),
  );

  issueCredential$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.issueCredential),
      switchMap(({ id, request }) =>
        this.integrationService
          .integrationIssueCredential(this.env.current(), id, request, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((res) => ServiceDetailActions.issueCredentialSuccess({ serviceId: id, response: res.data! })),
            catchError((error) => of(ServiceDetailActions.issueCredentialFailure({ error: normalizeApiError(error) }))),
          ),
      ),
    ),
  );

  revokeCredential$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.revokeCredential),
      switchMap(({ id, credId, reason }) =>
        this.integrationService.integrationRevokeCredential(this.env.current(), id, credId).pipe(
          map(() => ServiceDetailActions.revokeCredentialSuccess({ serviceId: id, credId })),
          catchError((error) => of(ServiceDetailActions.revokeCredentialFailure({ error: normalizeApiError(error) }))),
        ),
      ),
    ),
  );

  grantTopicPermission$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.grantTopicPermission),
      switchMap(({ id, topicId }) =>
        this.integrationService.integrationGrantTopicPermission(this.env.current(), id, topicId).pipe(
          map((res) =>
            ServiceDetailActions.grantTopicPermissionSuccess({
              serviceId: id,
              response: res.data!,
            }),
          ),
          catchError((error) =>
            of(
              ServiceDetailActions.grantTopicPermissionFailure({
                error: normalizeApiError(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  revokeTopicPermission$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.revokeTopicPermission),
      switchMap(({ id, permissionId }) =>
        this.integrationService.integrationRevokeTopicPermission(this.env.current(), id, permissionId).pipe(
          map(() =>
            ServiceDetailActions.revokeTopicPermissionSuccess({
              serviceId: id,
              permissionId,
            }),
          ),
          catchError((error) =>
            of(
              ServiceDetailActions.revokeTopicPermissionFailure({
                error: normalizeApiError(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  updateProcessPermissions$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.updateProcessPermissions),
      switchMap(({ id, request }) =>
        this.integrationService.integrationUpdateProcessPermissions(this.env.current(), id, request).pipe(
          map((res) => {
            if (!res.data) {
              return ServiceDetailActions.updateProcessPermissionsFailure({
                error: {
                  code: 'EMPTY_UPDATE_PROCESS_PERMISSIONS',
                  message: 'Backend trả về dữ liệu rỗng.',
                },
              });
            }
            return ServiceDetailActions.updateProcessPermissionsSuccess({
              serviceId: id,
              items: res.data,
            });
          }),
          catchError((error) =>
            of(
              ServiceDetailActions.updateProcessPermissionsFailure({
                error: normalizeApiError(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  healthCheck$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.healthCheck),
      switchMap(({ id }) =>
        this.integrationService.integrationHealthCheck(this.env.current(), id).pipe(
          map((res) => ServiceDetailActions.healthCheckSuccess({ serviceId: id, response: res.data! })),
          catchError((error) => of(ServiceDetailActions.healthCheckFailure({ error: normalizeApiError(error) }))),
        ),
      ),
    ),
  );

  updateService$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.updateService),
      switchMap(({ id, request }) =>
        this.integrationService
          .integrationUpdate(this.env.current(), id, request, 'body', false, {
            httpHeaderAccept: 'application/json' as any,
          })
          .pipe(
            map((res) => ServiceDetailActions.updateServiceSuccess({ serviceId: id, response: res.data! })),
            catchError((error) => of(ServiceDetailActions.updateServiceFailure({ error: normalizeApiError(error) }))),
          ),
      ),
    ),
  );

  suspendService$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.suspendService),
      switchMap(({ id, reason }) =>
        this.integrationService.integrationSuspendService(this.env.current(), id, { reason }).pipe(
          map((res) => ServiceDetailActions.suspendServiceSuccess({ serviceId: id, response: res.data! })),
          catchError((error) => of(ServiceDetailActions.suspendServiceFailure({ error: normalizeApiError(error) }))),
        ),
      ),
    ),
  );

  activateService$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.activateService),
      switchMap(({ id }) =>
        this.integrationService.integrationActivateService(this.env.current(), id).pipe(
          map((res) => ServiceDetailActions.activateServiceSuccess({ serviceId: id, response: res.data! })),
          catchError((error) => of(ServiceDetailActions.activateServiceFailure({ error: normalizeApiError(error) }))),
        ),
      ),
    ),
  );

  unregisterService$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.unregisterService),
      switchMap(({ id, reason, confirmId }) =>
        this.integrationService.integrationUnregisterService(this.env.current(), id).pipe(
          map(() => ServiceDetailActions.unregisterServiceSuccess({ id })),
          catchError((error) => of(ServiceDetailActions.unregisterServiceFailure({ error: normalizeApiError(error) }))),
        ),
      ),
    ),
  );

  refreshAfterMutation$ = createEffect(() =>
    this.actions$.pipe(
      ofType(
        ServiceDetailActions.issueCredentialSuccess,
        ServiceDetailActions.revokeCredentialSuccess,
        ServiceDetailActions.updateServiceSuccess,
        ServiceDetailActions.suspendServiceSuccess,
        ServiceDetailActions.activateServiceSuccess,
      ),
      map(({ serviceId }) => ServiceDetailActions.loadDetail({ id: serviceId })),
    ),
  );

  // ==========================================================================
  // Topic Permissions — Grouped view
  // ==========================================================================

  loadGroupedPermissions$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadGroupedTopicPermissions),
      switchMap(({ serviceId, filter }) =>
        this.integrationService.integrationGetGroupedTopicPermissions(this.env.current(), serviceId, filter).pipe(
          map((res) => {
            if (!res.data) {
              return ServiceDetailActions.loadGroupedTopicPermissionsFailure({
                error: normalizeApiError(new Error('Empty grouped permissions response')),
              });
            }
            return ServiceDetailActions.loadGroupedTopicPermissionsSuccess({
              response: res.data,
            });
          }),
          catchError((error) =>
            of(
              ServiceDetailActions.loadGroupedTopicPermissionsFailure({
                error: normalizeApiError(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  // Auto-load lần đầu khi detail load xong
  autoLoadGroupedOnDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadDetailSuccess),
      filter(({ response }) => !!response.service?.id),
      map(({ response }) =>
        ServiceDetailActions.loadGroupedTopicPermissions({
          serviceId: response.service.id,
          filter: {},
        }),
      ),
    ),
  );

  // Reload khi filter đổi — lấy serviceId từ state
  reloadGroupedOnFilterChange$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.setTopicPermissionFilter),
      withLatestFrom(this.store.select(selectServiceDetailState)),
      filter(([, state]) => !!state?.detail?.service?.id),
      map(([action, state]) =>
        ServiceDetailActions.loadGroupedTopicPermissions({
          serviceId: state.detail!.service!.id,
          filter: action.filter,
        }),
      ),
    ),
  );

  // Reload sau khi grant/revoke lẻ (không reload toàn bộ detail)
  reloadGroupedOnGrantRevoke$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.grantTopicPermissionSuccess, ServiceDetailActions.revokeTopicPermissionSuccess),
      withLatestFrom(this.store.select(selectServiceDetailState)),
      filter(([, state]) => !!state?.detail?.service?.id),
      map(([, state]) =>
        ServiceDetailActions.loadGroupedTopicPermissions({
          serviceId: state.detail!.service!.id,
          filter: state.topicPermissions.filter,
        }),
      ),
    ),
  );

  // ==========================================================================
  // Topic Permissions — Bulk grant
  // ==========================================================================

  bulkGrant$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.bulkGrantTopicPermissions),
      switchMap(({ serviceId, topicIds }) =>
        this.integrationService.integrationBulkGrantTopicPermissions(this.env.current(), serviceId, topicIds).pipe(
          map((res) => {
            if (!res.data) {
              return ServiceDetailActions.bulkGrantTopicPermissionsFailure({
                error: normalizeApiError(new Error('Empty bulk grant response')),
              });
            }
            return ServiceDetailActions.bulkGrantTopicPermissionsSuccess({
              response: res.data,
            });
          }),
          catchError((error) =>
            of(
              ServiceDetailActions.bulkGrantTopicPermissionsFailure({
                error: normalizeApiError(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  // Sau bulk grant thành công → reload grouped view
  reloadGroupedOnBulkGrant$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.bulkGrantTopicPermissionsSuccess),
      withLatestFrom(this.store.select(selectServiceDetailState)),
      filter(([, state]) => !!state?.detail?.service?.id),
      map(([, state]) =>
        ServiceDetailActions.loadGroupedTopicPermissions({
          serviceId: state.detail!.service!.id,
          filter: state.topicPermissions.filter,
        }),
      ),
    ),
  );
  // ==========================================================================
  // Recent failures
  // ==========================================================================
  loadRecentFailures$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadRecentFailures),
      switchMap(({ serviceId, hours, limit }) =>
        this.integrationService.integrationGetRecentFailures(this.env.current(), serviceId, hours, limit).pipe(
          map((res) => ServiceDetailActions.loadRecentFailuresSuccess({ items: res.data ?? [] })),
          catchError((error) =>
            of(ServiceDetailActions.loadRecentFailuresFailure({ error: normalizeApiError(error) })),
          ),
        ),
      ),
    ),
  );

  // ==========================================================================
  // Service metrics
  // ==========================================================================
  loadServiceMetrics$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadServiceMetrics),
      switchMap(({ serviceId, days }) =>
        this.integrationService.integrationGetServiceMetrics(this.env.current(), serviceId, days).pipe(
          map((res) => ServiceDetailActions.loadServiceMetricsSuccess({ items: res.data ?? [] })),
          catchError((error) =>
            of(ServiceDetailActions.loadServiceMetricsFailure({ error: normalizeApiError(error) })),
          ),
        ),
      ),
    ),
  );

  // ==========================================================================
  // Process permissions
  // ==========================================================================
  loadProcessPermissions$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadProcessPermissions),
      switchMap(({ serviceId }) =>
        this.integrationService.integrationListProcessPermissions(this.env.current(), serviceId).pipe(
          map((res) => ServiceDetailActions.loadProcessPermissionsSuccess({ items: res.data ?? [] })),
          catchError((error) =>
            of(ServiceDetailActions.loadProcessPermissionsFailure({ error: normalizeApiError(error) })),
          ),
        ),
      ),
    ),
  );

  // Auto-load khi detail load xong — gom 3 request con
  autoLoadDetailTabs$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadDetailSuccess),
      filter(({ response }) => !!response.service?.id),
      mergeMap(({ response }) => {
        const serviceId = response.service.id;
        return [
          ServiceDetailActions.loadRecentFailures({ serviceId, hours: 24, limit: 20 }),
          ServiceDetailActions.loadServiceMetrics({ serviceId, days: 7 }),
          ServiceDetailActions.loadProcessPermissions({ serviceId }),
        ];
      }),
    ),
  );

  // Toast thông báo kết quả bulk grant
  toastBulkGrant$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(ServiceDetailActions.bulkGrantTopicPermissionsSuccess),
        tap(({ response }) => {
          const granted = response.granted.length;
          const skipped = response.skipped.length;
          const failed = response.failed.length;

          if (failed === 0 && skipped === 0) {
            this.toast.success(`Đã cấp ${granted} quyền topic`);
          } else if (failed === 0) {
            this.toast.success(`Đã cấp ${granted} quyền mới, bỏ qua ${skipped} topic đã có quyền`);
          } else {
            this.toast.warning(`Đã cấp ${granted}, bỏ qua ${skipped}, ${failed} topic thất bại`);
          }
        }),
      ),
    { dispatch: false },
  );

  // ==========================================================================
  // LIVE STATS — HTTP load + polling
  // ==========================================================================
  readonly loadLiveStats$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadLiveStats),
      switchMap(({ serviceId }) =>
        this.integrationService.integrationGetLiveStats(this.env.current(), serviceId).pipe(
          map((response) => {
            if (!response.data) {
              return ServiceDetailActions.loadLiveStatsFailure({
                error: normalizeApiError(new Error('Empty live-stats response')),
              });
            }
            return ServiceDetailActions.loadLiveStatsSuccess({ response: response.data });
          }),
          catchError((error) => of(ServiceDetailActions.loadLiveStatsFailure({ error: normalizeApiError(error) }))),
        ),
      ),
    ),
  );

  readonly startLiveStatsPolling$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.startLiveStatsPolling),
      switchMap(({ serviceId, intervalMs }) =>
        timer(0, intervalMs).pipe(
          map(() => ServiceDetailActions.loadLiveStats({ serviceId })),
          takeUntil(this.actions$.pipe(ofType(ServiceDetailActions.stopLiveStatsPolling, ServiceDetailActions.reset))),
        ),
      ),
    ),
  );

  // Auto start polling khi detail load xong
  readonly autoStartLiveStatsPolling$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadDetailSuccess),
      filter(({ response }) => !!response.service?.id),
      map(({ response }) =>
        ServiceDetailActions.startLiveStatsPolling({
          serviceId: response.service.id,
          intervalMs: 30_000,
        }),
      ),
    ),
  );

  // Auto stop polling khi rời trang (handled by reset in ngOnDestroy)
  // Seed WorkerStatusStore khi có response để có data ngay tức thì
  readonly seedWorkersFromLiveStats$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(ServiceDetailActions.loadLiveStatsSuccess),
        tap(({ response }) => {
          try {
            this.workerStatus.seedFromLiveStats(response.service.id, response.workers);
          } catch (err) {
            // silently ignore
          }
        }),
      ),
    { dispatch: false },
  );

  // ==========================================================================
  // Service metrics — Range query (Phase 2)
  // ==========================================================================

  /**
   * Trigger load khi user đổi preset, custom range, granularity, hoặc toggle compare.
   * Dùng `withLatestFrom` để lấy filter mới nhất từ state sau khi reducer đã apply.
   *
   * Lưu ý: reducer của `setMetricsRangePreset`/`setMetricsRangeCustom`/... chỉ
   * cập nhật filter, KHÔNG đổi status. Effect này chịu trách nhiệm dispatch
   * `loadServiceMetricsRange` để bắt đầu chu kỳ load.
   */
  readonly reloadMetricsRangeOnFilterChange$ = createEffect(() =>
    this.actions$.pipe(
      ofType(
        ServiceDetailActions.setMetricsRangePreset,
        ServiceDetailActions.setMetricsRangeCustom,
        ServiceDetailActions.setMetricsGranularity,
        ServiceDetailActions.toggleMetricsCompare,
      ),
      withLatestFrom(this.store.select(selectServiceDetailState)),
      filter(([, state]) => !!state?.detail?.service?.id),
      map(([, state]) =>
        ServiceDetailActions.loadServiceMetricsRange({
          serviceId: state.detail!.service!.id,
        }),
      ),
    ),
  );

  /**
   * Gọi API range query. `serviceId` được truyền vào action, còn `from/to/granularity`
   * được lấy từ state — đảm bảo dùng filter mới nhất sau khi reducer apply.
   */
  readonly loadServiceMetricsRange$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadServiceMetricsRange),
      withLatestFrom(this.store.select(selectServiceDetailState)),
      switchMap(([{ serviceId }, state]) => {
        const filter = state.metricsRange.filter;

        if (!filter.from || !filter.to) {
          return of(
            ServiceDetailActions.loadServiceMetricsRangeFailure({
              error: {
                code: 'METRICS_RANGE_MISSING',
                message: 'Khoảng thời gian chưa được xác định.',
              },
            }),
          );
        }

        return this.integrationService
          .integrationGetServiceMetricsRange(this.env.current(), serviceId, {
            from: filter.from,
            to: filter.to,
            granularity: filter.granularity,
            comparePrevious: filter.comparePrevious,
          })
          .pipe(
            map((res) => {
              if (!res.data) {
                return ServiceDetailActions.loadServiceMetricsRangeFailure({
                  error: {
                    code: 'EMPTY_METRICS_RANGE',
                    message: 'Backend trả về dữ liệu metrics rỗng.',
                  },
                });
              }
              return ServiceDetailActions.loadServiceMetricsRangeSuccess({
                response: res.data,
              });
            }),
            catchError((error) =>
              of(
                ServiceDetailActions.loadServiceMetricsRangeFailure({
                  error: normalizeApiError(error),
                }),
              ),
            ),
          );
      }),
    ),
  );

  /**
   * Tự động load metrics range lần đầu khi detail load xong.
   * Reducer của `loadServiceMetricsRange` sẽ tự resolve from/to từ preset mặc định (7d).
   */
  readonly autoLoadMetricsRangeOnDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceDetailActions.loadDetailSuccess),
      filter(({ response }) => !!response.service?.id),
      map(({ response }) =>
        ServiceDetailActions.loadServiceMetricsRange({
          serviceId: response.service.id,
        }),
      ),
    ),
  );
}
