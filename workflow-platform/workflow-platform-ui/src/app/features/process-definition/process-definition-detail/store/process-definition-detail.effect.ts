import { normalizeApiError } from '../../../../core/http/http-error.util';
import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { merge, of, timer } from 'rxjs';
import { catchError, filter, map, switchMap, takeUntil, tap, withLatestFrom } from 'rxjs/operators';
import { ProcessDefinitionDetailActions } from './process-definition-detail.action';
import { ProcessDefinitionService } from '../../services/process-definition.service';
import { ProcessDefinitionDetailState } from '../types/process-definition-detail.state';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { ToastService } from '../../../../share/ui/toast/toast.service';
import { PerformanceInsightService } from '../../../selfhealing/services/performance-insight.service';

@Injectable()
export class ProcessDefinitionDetailEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(ProcessDefinitionService);
  private readonly store = inject(Store);
  private readonly env = inject(EnvContextService);
  private readonly toast = inject(ToastService);
  private readonly perfApi = inject(PerformanceInsightService);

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
  readonly loadPerformanceInsights$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.loadPerformanceInsights),
      switchMap(({ processKey }) =>
        this.perfApi.list({ processKey, page: 1, pageSize: 20 }).pipe(
          map((res) => ProcessDefinitionDetailActions.loadPerformanceInsightsSuccess({ items: res.items })),
          catchError((error) =>
            of(
              ProcessDefinitionDetailActions.loadPerformanceInsightsFailure({
                error: normalizeApiError(error),
              }),
            ),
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

  loadReview$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.loadReview),
      switchMap(({ id, versionNumber }) =>
        this.api.processDefinitionListBpmnReviews(this.env.current(), versionNumber.toString()).pipe(
          map((r) => {
            const latest = (r.data ?? [])[0] ?? null;
            return ProcessDefinitionDetailActions.loadReviewSuccess({ versionNumber, review: latest });
          }),
          catchError((error) =>
            of(ProcessDefinitionDetailActions.loadReviewFailure({ error: normalizeApiError(error) })),
          ),
        ),
      ),
    ),
  );

  triggerReview$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.triggerReview),
      switchMap(({ id, versionNumber }) =>
        this.api.processDefinitionTriggerBpmnReview(this.env.current(), versionNumber.toString()).pipe(
          map((r) => ProcessDefinitionDetailActions.triggerReviewSuccess({ versionNumber, review: r.data! })),
          catchError((error) =>
            of(ProcessDefinitionDetailActions.triggerReviewFailure({ error: normalizeApiError(error) })),
          ),
        ),
      ),
    ),
  );

  acceptFinding$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.acceptFinding),
      switchMap(({ findingId, versionNumber, note }) =>
        this.api.processDefinitionAcceptFinding(this.env.current(), findingId, { note }).pipe(
          map((r) => ProcessDefinitionDetailActions.acceptFindingSuccess({ finding: r.data!, versionNumber })),
          catchError((error) =>
            of(ProcessDefinitionDetailActions.acceptFindingFailure({ error: normalizeApiError(error) })),
          ),
        ),
      ),
    ),
  );

  dismissFinding$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.dismissFinding),
      switchMap(({ findingId, versionNumber, note }) =>
        this.api.processDefinitionDismissFinding(this.env.current(), findingId, { note }).pipe(
          map((r) => ProcessDefinitionDetailActions.dismissFindingSuccess({ finding: r.data!, versionNumber })),
          catchError((error) =>
            of(ProcessDefinitionDetailActions.dismissFindingFailure({ error: normalizeApiError(error) })),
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

  toastReviewSuccess$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(
          ProcessDefinitionDetailActions.acceptFindingSuccess,
          ProcessDefinitionDetailActions.dismissFindingSuccess,
        ),
        tap(({ finding }) => {
          const msg = finding.reviewStatus === 'ACCEPTED' ? 'Đã chấp nhận vấn đề' : 'Đã bỏ qua vấn đề';
          this.toast.success(msg);
        }),
      ),
    { dispatch: false },
  );

  toastReviewFailure$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(
          ProcessDefinitionDetailActions.acceptFindingFailure,
          ProcessDefinitionDetailActions.dismissFindingFailure,
          ProcessDefinitionDetailActions.triggerReviewFailure,
        ),
        tap(({ error }) => {
          this.toast.error(error.message || 'Thao tác đánh giá thất bại');
        }),
      ),
    { dispatch: false },
  );

  /**
   * Poll review đang chạy. Mỗi 3s load lại cho tới khi review terminal.
   * Stop khi: user reset tab, hoặc review đã COMPLETED/FAILED.
   */
  pollRunningReview$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.loadReviewSuccess, ProcessDefinitionDetailActions.triggerReviewSuccess),
      filter(({ review }) => review != null && (review.status === 'PENDING' || review.status === 'RUNNING')),
      switchMap(({ versionNumber }) =>
        timer(3000, 3000).pipe(
          takeUntil(
            merge(
              this.actions$.pipe(
                ofType(
                  ProcessDefinitionDetailActions.loadReviewSuccess,
                  ProcessDefinitionDetailActions.triggerReviewSuccess,
                ),
                filter(({ review }) => review == null || (review.status !== 'PENDING' && review.status !== 'RUNNING')),
              ),
              this.actions$.pipe(ofType(ProcessDefinitionDetailActions.resetReview)),
            ),
          ),
          map(() =>
            ProcessDefinitionDetailActions.loadReview({
              id: '',
              versionNumber,
            }),
          ),
        ),
      ),
    ),
  );
}
