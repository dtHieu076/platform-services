import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Action, Store } from '@ngrx/store';
import { EMPTY, Observable, of, timer } from 'rxjs';
import {
  catchError,
  concatMap,
  filter,
  map,
  switchMap,
  takeUntil,
  withLatestFrom,
} from 'rxjs/operators';

import { ProcessInstanceDetailActions } from './process-instance-detail.action';
import { ProcessInstanceService } from '../../../../core/api';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { ProcessInstanceDetailState } from '../types/process-instance-detail.state';

@Injectable()
export class ProcessInstanceDetailEffects {
  private actions$ = inject(Actions);
  private store = inject(
    Store<{ processInstanceDetail: ProcessInstanceDetailState }>
  );
  private processInstanceService = inject(ProcessInstanceService);
  private env = inject(EnvContextService);

  // ==========================================================================
  // US-013: Load Detail
  // ==========================================================================
  loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.loadDetail),
      switchMap(({ id, includeVariables, includeActiveElements }) =>
        this.processInstanceService
          .getById3(
            this.env.current(),
            id,
            includeVariables ?? true,
            includeActiveElements ?? true
          )
          .pipe(
            map((response) =>
              ProcessInstanceDetailActions.loadDetailSuccess({
                response: response.data!,
              })
            ),
            catchError((error) =>
              of(ProcessInstanceDetailActions.loadDetailFailure({ error }))
            )
          )
      )
    )
  );

  // US-013: Refresh Detail — dùng lại currentId + includeVariables/includeActiveElements đã lưu
  refreshDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.refreshDetail),
      withLatestFrom(this.store.select((s) => s.processInstanceDetail?.load)),
      filter(([_, load]) => !!load?.currentId),
      map(([_, load]) =>
        ProcessInstanceDetailActions.loadDetail({
          id: load!.currentId!,
          includeVariables: load!.includeVariables,
          includeActiveElements: load!.includeActiveElements,
        })
      )
    )
  );

  // Retry — chỉ thay alias thành loadDetail để tránh loop
  retryLoadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.retryLoadDetail),
      withLatestFrom(this.store.select((s) => s.processInstanceDetail?.load)),
      filter(([_, load]) => !!load?.currentId),
      map(([_, load]) =>
        ProcessInstanceDetailActions.loadDetail({
          id: load!.currentId!,
          includeVariables: load!.includeVariables,
          includeActiveElements: load!.includeActiveElements,
        })
      )
    )
  );

  // Sau mọi action ghi thành công → Refresh Detail để đồng bộ từ backend
  refreshAfterWrite$ = createEffect(() =>
    this.actions$.pipe(
      ofType(
        ProcessInstanceDetailActions.suspendSuccess,
        ProcessInstanceDetailActions.resumeSuccess,
        ProcessInstanceDetailActions.terminateSuccess,
        ProcessInstanceDetailActions.updateVariableSuccess,
        ProcessInstanceDetailActions.moveTokenSuccess
      ),
      map(() => ProcessInstanceDetailActions.refreshDetail())
    )
  );

  // ==========================================================================
  // US-013 MỚI: Khi chuyển sang tab 'diagram' lần đầu → load BPMN
  // ==========================================================================
  autoLoadBpmnOnDiagramTab$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.setActiveTab),
      filter(({ tab }) => tab === 'diagram'),
      withLatestFrom(this.store.select((s) => s.processInstanceDetail)),
      filter(
        ([_, s]) =>
          !!s?.load?.currentId &&
          s?.bpmn?.status !== 'succeeded' &&
          s?.bpmn?.status !== 'loading'
      ),
      map(([_, s]) =>
        ProcessInstanceDetailActions.loadBPMN({ id: s!.load.currentId! })
      )
    )
  );

  // ==========================================================================
  // US-020 MR: Auto-refresh Summary Polling
  // ==========================================================================
  // ASSUMED-CONTRACT
  //   API cần bổ sung: GET /api/v1/process-instances/{id}/summary
  //   Chức năng      : Trả lightweight summary phục vụ polling auto-refresh
  //                    (chỉ ~500 bytes).
  //   Response DTO   : ProcessInstanceSummary {
  //                       id: string;
  //                       status: string;
  //                       activeElementsCount: number;
  //                       openIncidentsCount: number;
  //                       endTime?: string;
  //                    }
  //   Service method : processInstanceService.getSummary(xEnvironment, id)
  //                     => Observable<ApiResponse<ProcessInstanceSummary>>
  startSummaryPolling$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.startSummaryPolling),
      switchMap(({ id, intervalMs }) =>
        timer(0, intervalMs).pipe(
          takeUntil(
            this.actions$.pipe(
              ofType(
                ProcessInstanceDetailActions.stopSummaryPolling,
                ProcessInstanceDetailActions.reset
              )
            )
          ),
          map(() => ProcessInstanceDetailActions.pollSummary({ id }))
        )
      )
    )
  );

  pollSummary$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.pollSummary),
      withLatestFrom(this.store.select((s) => s.processInstanceDetail)),
      // US-020/S2: skip khi tab bị ẩn
      filter(([_, s]) => !s?.summaryPolling?.tabHidden),
      switchMap(([{ id }]) => {
        const call$ = (this.processInstanceService as any).getSummary(
          this.env.current(),
          id
        ) as Observable<{
          data?: {
            id: string;
            status: string;
            activeElementsCount: number;
            openIncidentsCount: number;
            endTime?: string;
          };
        }>;

        return call$.pipe(
          map((response): Action => {
            const d = response?.data;
            if (!d) {
              return ProcessInstanceDetailActions.pollSummaryFailure({
                error: new Error('Empty summary response'),
              });
            }
            return ProcessInstanceDetailActions.pollSummarySuccess({
              summary: {
                id: d.id,
                status: d.status,
                activeElementsCount: d.activeElementsCount,
                openIncidentsCount: d.openIncidentsCount,
                endTime: d.endTime,
              },
            });
          }),
          catchError(
            (error): Observable<Action> =>
              of(ProcessInstanceDetailActions.pollSummaryFailure({ error }))
          )
        );
      })
    )
  );

  // US-020/S1: Detect thay đổi status/counts → dispatch Summary Detected Change
  detectSummaryChange$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.pollSummarySuccess),
      withLatestFrom(this.store.select((s) => s.processInstanceDetail)),
      filter(([{ summary }, s]) => {
        const detail = s?.load?.detail;
        if (!detail) return false;
        const activeCount = detail.activeElements?.length ?? 0;
        const incidentCount = detail.openIncidents?.length ?? 0;
        return (
          detail.status !== summary.status ||
          activeCount !== summary.activeElementsCount ||
          incidentCount !== summary.openIncidentsCount
        );
      }),
      map(([{ summary }]) =>
        ProcessInstanceDetailActions.summaryDetectedChange({ summary })
      )
    )
  );

  // Khi detect change → refresh full detail
  refreshOnSummaryChange$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.summaryDetectedChange),
      map(() => ProcessInstanceDetailActions.refreshDetail())
    )
  );

  // Khi status chuyển sang completed/terminated → stop polling
  stopPollingWhenEnded$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.pollSummarySuccess),
      filter(
        ({ summary }) =>
          summary.status === 'completed' || summary.status === 'terminated'
      ),
      map(() => ProcessInstanceDetailActions.stopSummaryPolling())
    )
  );

  // US-020/S2: Tab visibility đổi — pause polling khi hidden, resume khi visible
  handleTabVisibility$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.tabVisibilityChanged),
      withLatestFrom(this.store.select((s) => s.processInstanceDetail)),
      concatMap(([{ hidden }, s]) => {
        const load = s?.load;
        const polling = s?.summaryPolling;
        if (!load?.currentId) return EMPTY;

        // Khi tab visible trở lại và instance vẫn đang running → khởi động lại polling
        if (
          !hidden &&
          !polling?.polling &&
          load.detail?.status === 'running'
        ) {
          return of(
            ProcessInstanceDetailActions.startSummaryPolling({
              id: load.currentId,
              intervalMs: polling?.intervalMs ?? 10_000,
            })
          );
        }

        // Khi tab ẩn — pollSummary$ đã tự skip. Không dispatch gì thêm.
        return EMPTY;
      })
    )
  );

  // Sau khi loadDetailSuccess, nếu status='running' → tự động bắt đầu polling
  autoStartPollingOnLoad$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.loadDetailSuccess),
      withLatestFrom(this.store.select((s) => s.processInstanceDetail)),
      filter(
        ([{ response }, s]) =>
          response.status === 'running' && !s?.summaryPolling?.polling
      ),
      map(([{ response }, s]) =>
        ProcessInstanceDetailActions.startSummaryPolling({
          id: response.id!,
          intervalMs: s?.summaryPolling?.intervalMs ?? 10_000,
        })
      )
    )
  );

  // ==========================================================================
  // US-019 MR: BPMN Diagram
  // ==========================================================================
  // ASSUMED-CONTRACT
  //   API cần bổ sung: GET /api/v1/process-instances/{id}/bpmn
  //   Chức năng      : Trả về BPMN XML của version tương ứng với instance
  //                    (US-019/S3: BE cần check size > 10MB → 500).
  //   Response       : text/xml (string)
  //   Service method : processInstanceService.getBpmnXml(xEnvironment, id)
  //                     => Observable<string>
  loadBPMN$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.loadBPMN),
      switchMap(({ id }) => {
        const call$ = (this.processInstanceService as any).getBpmnXml(
          this.env.current(),
          id
        ) as Observable<string>;

        return call$.pipe(
          map((xml): Action =>
            ProcessInstanceDetailActions.loadBPMNSuccess({ xml: xml ?? '' })
          ),
          catchError(
            (error): Observable<Action> =>
              of(ProcessInstanceDetailActions.loadBPMNFailure({ error }))
          )
        );
      })
    )
  );

  // US-019/S4: Click element trên diagram → mở Move Token Modal
  //   Chỉ mở khi instance đang cho phép Move Token (running/suspended/incident)
  //   và active elements đã có trong detail để lấy fromElementInstanceKey.
  openMoveTokenFromDiagram$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.selectBPMNElement),
      withLatestFrom(this.store.select((s) => s.processInstanceDetail)),
      concatMap(([{ elementId }, s]) => {
        const detail = s?.load?.detail;
        if (!detail) return EMPTY;

        const canMove = ['running', 'suspended', 'incident'].includes(
          detail.status ?? ''
        );
        if (!canMove) return EMPTY;

        // Lấy element đang active đầu tiên làm "from" nếu có
        const first = detail.activeElements?.[0];
        if (!first) return EMPTY;

        return of(
          ProcessInstanceDetailActions.openMoveTokenModal({
            fromElementInstanceKey: first.elementInstanceKey!,
            fromElementId: first.elementId!,
            toElementId: elementId,
          })
        );
      })
    )
  );

  // ==========================================================================
  // US-014: Suspend / Resume
  // ==========================================================================
  suspend$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.suspend),
      switchMap(({ id }) =>
        this.processInstanceService.suspend(this.env.current(), id).pipe(
          map((response) =>
            ProcessInstanceDetailActions.suspendSuccess({
              response: response.data!,
            })
          ),
          catchError((error) =>
            of(ProcessInstanceDetailActions.suspendFailure({ error }))
          )
        )
      )
    )
  );

  resume$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.resume),
      switchMap(({ id }) =>
        this.processInstanceService.resume(this.env.current(), id).pipe(
          map((response) =>
            ProcessInstanceDetailActions.resumeSuccess({
              response: response.data!,
            })
          ),
          catchError((error) =>
            of(ProcessInstanceDetailActions.resumeFailure({ error }))
          )
        )
      )
    )
  );

  // Suspend/Resume xong → cập nhật trạng thái polling cho phù hợp status mới
  syncPollingAfterSuspendResume$ = createEffect(() =>
    this.actions$.pipe(
      ofType(
        ProcessInstanceDetailActions.suspendSuccess,
        ProcessInstanceDetailActions.resumeSuccess
      ),
      withLatestFrom(this.store.select((s) => s.processInstanceDetail)),
      concatMap(([_, s]) => {
        const detail = s?.load?.detail;
        const load = s?.load;
        const polling = s?.summaryPolling;
        if (!detail || !load?.currentId) return EMPTY;

        // running → đảm bảo polling ON
        if (detail.status === 'running' && !polling?.polling) {
          return of(
            ProcessInstanceDetailActions.startSummaryPolling({
              id: load.currentId,
              intervalMs: polling?.intervalMs ?? 10_000,
            })
          );
        }
        // suspended → tắt polling để tiết kiệm request
        if (detail.status !== 'running' && polling?.polling) {
          return of(ProcessInstanceDetailActions.stopSummaryPolling());
        }
        return EMPTY;
      })
    )
  );

  // ==========================================================================
  // US-015: Terminate
  // ==========================================================================
  terminate$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.terminate),
      switchMap(
        ({
          id,
          reason,
          notifyActiveWorkers,
          // confirmedInstanceId chỉ dùng để validate ở FE trước khi dispatch;
          // BE hiện tại (spec) chưa cần field này trong body.
        }) =>
          this.processInstanceService
            .terminate(this.env.current(), id, { reason, notifyActiveWorkers })
            .pipe(
              map((response) =>
                ProcessInstanceDetailActions.terminateSuccess({
                  response: response.data!,
                })
              ),
              catchError((error) =>
                of(ProcessInstanceDetailActions.terminateFailure({ error }))
              )
            )
      )
    )
  );

  // Sau terminate thành công → stop polling luôn (instance đã kết thúc)
  stopPollingAfterTerminate$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.terminateSuccess),
      map(() => ProcessInstanceDetailActions.stopSummaryPolling())
    )
  );

  // ==========================================================================
  // US-017: Update Variable
  // ==========================================================================
  updateVariable$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.updateVariable),
      switchMap(
        ({
          id,
          variableName,
          newValue,
          scopeElementInstanceKey,
          reason,
          confirm,
          // confirmedInstanceId, variableType: FE validate; BE hiện tại không cần
          // (variableType chỉ dùng cho US-017/S6 khi BE nâng cấp).
        }) =>
          this.processInstanceService
            .updateVariable(this.env.current(), id, {
              variableName,
              newValue,
              scopeElementInstanceKey,
              reason,
              confirm,
            })
            .pipe(
              map((response) =>
                ProcessInstanceDetailActions.updateVariableSuccess({
                  response: response.data!,
                })
              ),
              catchError((error) =>
                of(ProcessInstanceDetailActions.updateVariableFailure({ error }))
              )
            )
      )
    )
  );

  // ==========================================================================
  // US-018: Move Token
  // ==========================================================================
  // ASSUMED-CONTRACT (cho load target elements)
  //   API cần bổ sung: GET /api/v1/process-instances/{id}/bpmn/target-elements
  //   Chức năng      : Parse BPMN XML và trả về danh sách element có thể "toElementId"
  //                    (chỉ task/gateway/event, loại sequence flow).
  //                    Cho phép BE re-use logic BPMN parser, tránh FE parse.
  //   Response DTO   : BpmnElementOption[] { elementId, elementName?, elementType }
  //   Service method : processInstanceService.getMovableTargetElements(xEnvironment, id)
  //                     => Observable<ApiResponse<BpmnElementOption[]>>
  //   Fallback       : Nếu API chưa có, FE có thể parse từ state.bpmn.xml đã load
  //                    trước đó — tuy nhiên tại effect vẫn code call như một API.
  loadMovableTargetElements$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.loadMovableTargetElements),
      switchMap(({ id }) => {
        const call$ = (this.processInstanceService as any).getMovableTargetElements(
          this.env.current(),
          id
        ) as Observable<{ data?: any[] }>;

        return call$.pipe(
          map((response): Action =>
            ProcessInstanceDetailActions.loadMovableTargetElementsSuccess({
              elements: response?.data ?? [],
            })
          ),
          catchError(
            (error): Observable<Action> =>
              of(
                ProcessInstanceDetailActions.loadMovableTargetElementsFailure({
                  error,
                })
              )
          )
        );
      })
    )
  );

  // Khi mở Move Token Modal → tự động load danh sách target elements
  autoLoadTargetsOnOpenMoveToken$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.openMoveTokenModal),
      withLatestFrom(this.store.select((s) => s.processInstanceDetail)),
      filter(([_, s]) => !!s?.load?.currentId),
      map(([_, s]) =>
        ProcessInstanceDetailActions.loadMovableTargetElements({
          id: s!.load.currentId!,
        })
      )
    )
  );

  moveToken$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.moveToken),
      switchMap(
        ({
          id,
          fromElementInstanceKey,
          fromElementId,
          toElementId,
          cancelCurrentToken,
          reason,
          confirm,
          // confirmedInstanceId: FE validate, BE không cần
        }) =>
          this.processInstanceService
            .moveToken(this.env.current(), id, {
              fromElementInstanceKey,
              fromElementId,
              toElementId,
              cancelCurrentToken,
              reason,
              confirm,
            })
            .pipe(
              map((response) =>
                ProcessInstanceDetailActions.moveTokenSuccess({
                  response: response.data!,
                })
              ),
              catchError((error) =>
                of(ProcessInstanceDetailActions.moveTokenFailure({ error }))
              )
            )
      )
    )
  );
}