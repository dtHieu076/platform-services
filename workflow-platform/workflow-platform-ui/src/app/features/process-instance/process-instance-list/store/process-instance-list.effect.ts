import { normalizeApiError } from '../../../../core/http/http-error.util';
﻿import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Action, Store } from '@ngrx/store';
import { Observable, of, timer, EMPTY } from 'rxjs';
import {
  catchError,
  concatMap,
  filter,
  map,
  switchMap,
  takeUntil,
  withLatestFrom,
} from 'rxjs/operators';

import {
  ProcessInstanceListActions,
  ProcessInstanceListFilter,
} from './process-instance-list.action';
import { ProcessInstanceService } from '../../services/process-instance.service';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { ProcessInstanceListState } from '../types/process-instance-list.state';

@Injectable()
export class ProcessInstanceListEffects {
  private actions$ = inject(Actions);
  private store = inject(Store<{ processInstanceList: ProcessInstanceListState }>);
  private processInstanceService = inject(ProcessInstanceService);
  private env = inject(EnvContextService);

  // ==========================================================================
  // US-012: Load List
  // ==========================================================================
  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.loadList),
      switchMap(({ filter: f }) =>
        this.processInstanceService
          .processInstanceList(
            this.env.current(),
            f.page ?? 1,
            f.pageSize ?? 20,
            f.status,
            f.processDefinitionId,
            f.processKey,
            f.businessKey,
            f.startedByServiceId,
            f.startedAfter,
            f.startedBefore,
            f.hasIncident,
            f.sortBy ?? 'startTime',
            f.sortDir ?? 'desc'
          )
          .pipe(
            map((response) =>
              ProcessInstanceListActions.loadListSuccess({
                items: response.data ?? [],
                pagination: response.pagination ?? null,
              })
            ),
            catchError((error) =>
              of(ProcessInstanceListActions.loadListFailure({ error:normalizeApiError(error)}))
            )
          )
      )
    )
  );

  // US-012: Refresh — dispatch lại Load List với lastFilter đang lưu
  refreshList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.refreshList),
      withLatestFrom(
        this.store.select((s) => s.processInstanceList?.lastFilter),
        this.store.select((s) => s.processInstanceList?.controls)
      ),
      map(([_, lastFilter, controls]) => {
        const f: ProcessInstanceListFilter = {
          ...(lastFilter || {}),
          page: controls?.currentPage ?? 1,
          pageSize: controls?.pageSize ?? 20,
          sortBy: controls?.sortBy ?? 'startTime',
          sortDir: controls?.sortDir ?? 'desc',
        };
        return ProcessInstanceListActions.loadList({ filter: f });
      })
    )
  );

  // Change Page / PageSize / Sort → dispatch loadList theo controls + lastFilter
  reloadOnControlChange$ = createEffect(() =>
    this.actions$.pipe(
      ofType(
        ProcessInstanceListActions.changePage,
        ProcessInstanceListActions.changePageSize,
        ProcessInstanceListActions.changeSort
      ),
      map(() => ProcessInstanceListActions.refreshList())
    )
  );

  // Apply Filter — controls đã bị reducer reset về page=1; effect dispatch Load List
  applyFilter$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.applyFilter),
      withLatestFrom(this.store.select((s) => s.processInstanceList?.controls)),
      map(([{ filter: f }, controls]) => {
        const merged: ProcessInstanceListFilter = {
          ...f,
          page: 1,
          pageSize: controls?.pageSize ?? 20,
          sortBy: controls?.sortBy ?? 'startTime',
          sortDir: controls?.sortDir ?? 'desc',
        };
        return ProcessInstanceListActions.loadList({ filter: merged });
      })
    )
  );

  // Reset Filter — controls đã bị reducer reset; effect dispatch load với filter mặc định
  resetFilter$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.resetFilter),
      map(() =>
        ProcessInstanceListActions.loadList({
          filter: {
            page: 1,
            pageSize: 20,
            status: ['running'],
            sortBy: 'startTime',
            sortDir: 'desc',
          },
        })
      )
    )
  );

  // ==========================================================================
  // Lookup: Active Process Definitions (autocomplete processKey)
  // ==========================================================================
  // ASSUMED-CONTRACT
  //   API cần bổ sung: GET /api/v1/process-definitions?status=active
  //   Chức năng      : Trả về danh sách process definition đang active thuộc scope caller
  //   DTO trả về     : ProcessDefinitionOption[] {
  //                       processDefinitionId: string;
  //                       processKey: string;
  //                       processName: string;
  //                       latestVersion: number;
  //                       ownerTeamName?: string;
  //                    }
  //   Service method : processDefinitionService.listActive(xEnvironment) => Observable<ApiResponse<ProcessDefinitionOption[]>>
  loadActiveProcessDefinitions$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.loadActiveProcessDefinitions),
      switchMap(() => {
        const call$ = (this.processInstanceService as any).processDefinitionLookupActiveDefinitions(
          this.env.current()
        ) as Observable<{ data?: any[] }>;

        return call$.pipe(
          map((response): Action =>
            ProcessInstanceListActions.loadActiveProcessDefinitionsSuccess({
              items: response?.data ?? [],
            })
          ),
          catchError(
            (error): Observable<Action> =>
              of(
                ProcessInstanceListActions.loadActiveProcessDefinitionsFailure({
                  error:normalizeApiError(error),
                })
              )
          )
        );
      })
    )
  );

  // ==========================================================================
  // Lookup: Active Services (dropdown filter startedByService)
  // ==========================================================================
  // ASSUMED-CONTRACT
  //   API cần bổ sung: GET /api/v1/services?status=active
  //   Chức năng      : Trả về danh sách service vệ tinh đang active
  //   DTO trả về     : ServiceOption[] { serviceId, serviceName, displayName? }
  //   Service method : serviceService.listActive(xEnvironment) => Observable<ApiResponse<ServiceOption[]>>
  loadActiveServices$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.loadActiveServices),
      switchMap(() => {
        const call$ = (this.processInstanceService as any).integrationLookupActiveServices(
          this.env.current()
        ) as Observable<{ data?: any[] }>;

        return call$.pipe(
          map((response): Action =>
            ProcessInstanceListActions.loadActiveServicesSuccess({
              items: response?.data ?? [],
            })
          ),
          catchError(
            (error): Observable<Action> =>
              of(ProcessInstanceListActions.loadActiveServicesFailure({ error:normalizeApiError(error)}))
          )
        );
      })
    )
  );

  // ==========================================================================
  // Lookup: Check Process Key Exists (US-011 MỚI — blur validate)
  // ==========================================================================
  // ASSUMED-CONTRACT
  //   API cần bổ sung: GET /api/v1/process-definitions/exists?processKey={key}
  //   Chức năng      : Trả về boolean processKey có tồn tại + thuộc scope caller
  //   DTO trả về     : { processKey: string; exists: boolean }
  //   Service method : processDefinitionService.checkExists(xEnvironment, processKey)
  //                     => Observable<ApiResponse<{ processKey: string; exists: boolean }>>
  checkProcessKeyExists$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.checkProcessKeyExists),
      switchMap(({ processKey }) => {
        const call$ = (this.processInstanceService as any).checkProcessKeyExists(
          this.env.current(),
          processKey
        ) as Observable<{ data?: { processKey: string; exists: boolean } }>;

        return call$.pipe(
          map((response): Action =>
            ProcessInstanceListActions.checkProcessKeyExistsSuccess({
              processKey,
              exists: response?.data?.exists ?? false,
            })
          ),
          catchError(
            (error): Observable<Action> =>
              of(
                ProcessInstanceListActions.checkProcessKeyExistsFailure({ error:normalizeApiError(error)})
              )
          )
        );
      })
    )
  );

  // ==========================================================================
  // US-011: Start Instance
  // ==========================================================================
  startInstance$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.startInstance),
      switchMap(({ request }) =>
        this.processInstanceService.processInstanceStart(this.env.current(), request).pipe(map((response: any) =>
            ProcessInstanceListActions.startInstanceSuccess({
              response: response.data!,
            })
          ),
          catchError((error) =>
            of(ProcessInstanceListActions.startInstanceFailure({ error:normalizeApiError(error)}))
          )
        )
      )
    )
  );

  // Sau Start thành công → tự động refresh danh sách
  startInstanceSuccessRefresh$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.startInstanceSuccess),
      map(() => ProcessInstanceListActions.refreshList())
    )
  );

  // ==========================================================================
  // US-015 MR/S1: Preview matched count trước khi bulk terminate
  // ==========================================================================
  // ASSUMED-CONTRACT
  //   API cần bổ sung: POST /api/v1/process-instances/bulk-terminate/preview
  //   Chức năng      : Đếm số instance matched với filter (đã loại completed/terminated)
  //                    trong scope caller, cap ở BULK_MAX_MATCH.
  //   Request DTO    : ProcessInstanceListFilter (dùng lại kiểu filter của list)
  //   Response DTO   : { matchedCount: number; cappedByMaxLimit: boolean }
  //   Service method : processInstanceService.previewBulkTerminate(xEnvironment, filter)
  //                     => Observable<ApiResponse<{ matchedCount: number; cappedByMaxLimit: boolean }>>
  previewBulkTerminate$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.previewBulkTerminateMatchCount),
      switchMap(({ filter: f }) => {
        const call$ = (this.processInstanceService as any).previewBulkTerminate(
          this.env.current(),
          { filter: f }
        ) as Observable<{ data?: { matchedCount: number } }>;

        return call$.pipe(
          map((response): Action =>
            ProcessInstanceListActions.previewBulkTerminateMatchCountSuccess({
              matchedCount: response?.data?.matchedCount ?? 0,
            })
          ),
          catchError(
            (error): Observable<Action> =>
              of(
                ProcessInstanceListActions.previewBulkTerminateMatchCountFailure({
                  error:normalizeApiError(error),
                })
              )
          )
        );
      })
    )
  );

  // ==========================================================================
  // US-015 MR: Bulk Terminate — sync ≤ 100 / async > 100
  // ==========================================================================
  // ASSUMED-CONTRACT
  //   API cần bổ sung: POST /api/v1/process-instances/bulk-terminate
  //   Chức năng      : Terminate hàng loạt theo filter. Sync khi matched ≤ 100 (HTTP 200),
  //                    async khi matched > 100 (HTTP 202 + backgroundJobId).
  //   Request DTO    : BulkTerminateProcessInstanceRequest {
  //                       filter: ProcessInstanceListFilter;
  //                       reason: string; confirm: boolean;
  //                       matchedCount: number;              // FE gửi để BE double-check
  //                       notifyActiveWorkers?: boolean;
  //                    }
  //   Response DTO   : BulkTerminateResponse {
  //                       mode: 'sync' | 'async';
  //                       matchedCount: number;
  //                       affectedCount?: number;            // sync
  //                       failedCount?: number;              // sync
  //                       backgroundJobId?: string;          // async
  //                    }
  //   Service method : processInstanceService.bulkTerminate(xEnvironment, request)
  //                     => Observable<ApiResponse<BulkTerminateResponse>>
  bulkTerminate$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.bulkTerminate),
      switchMap(({ filter: f, reason, confirm, matchedCount }) => {
        const call$ = (this.processInstanceService as any).bulkTerminate(
          this.env.current(),
          { filter: f, reason, confirm, matchedCount }
        ) as Observable<{
          data?: {
            mode: 'sync' | 'async';
            matchedCount: number;
            affectedCount?: number;
            failedCount?: number;
            backgroundJobId?: string;
          };
        }>;

        return call$.pipe(
          map((response): Action => {
            const d = response?.data;
            if (!d) {
              return ProcessInstanceListActions.bulkTerminateFailure({
                error: normalizeApiError(new Error('Empty response')),
              });
            }
            if (d.mode === 'async') {
              return ProcessInstanceListActions.bulkTerminateAsyncAccepted({
                matchedCount: d.matchedCount,
                backgroundJobId: d.backgroundJobId!,
              });
            }
            return ProcessInstanceListActions.bulkTerminateSyncSuccess({
              matchedCount: d.matchedCount,
              affectedCount: d.affectedCount ?? 0,
              failedCount: d.failedCount ?? 0,
            });
          }),
          catchError(
            (error): Observable<Action> =>
              of(ProcessInstanceListActions.bulkTerminateFailure({ error:normalizeApiError(error)}))
          )
        );
      })
    )
  );

  // Sau Bulk Terminate sync → refresh list
  bulkTerminateSyncRefresh$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.bulkTerminateSyncSuccess),
      map(() => ProcessInstanceListActions.refreshList())
    )
  );

  // Sau Bulk Terminate async → tự động mở Tracking Modal + bắt đầu polling
  bulkTerminateAsyncOpenTracking$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.bulkTerminateAsyncAccepted),
      concatMap(({ backgroundJobId }) => [
        ProcessInstanceListActions.openBulkTrackingModal({ backgroundJobId }),
        ProcessInstanceListActions.startPollingBackgroundJob({
          backgroundJobId,
          intervalMs: 5000,
        }),
      ])
    )
  );

  // ==========================================================================
  // US-015 MR/S2: Polling Background Job
  // ==========================================================================
  startPollingBackgroundJob$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.startPollingBackgroundJob),
      switchMap(({ backgroundJobId, intervalMs }) =>
        timer(0, intervalMs).pipe(
          takeUntil(
            this.actions$.pipe(
              ofType(
                ProcessInstanceListActions.stopPollingBackgroundJob,
                ProcessInstanceListActions.closeBulkTrackingModal
              )
            )
          ),
          map(() =>
            ProcessInstanceListActions.pollBackgroundJob({ backgroundJobId })
          )
        )
      )
    )
  );

  // ASSUMED-CONTRACT
  //   API cần bổ sung: GET /api/v1/background-jobs/{id}
  //   Chức năng      : Trả về tiến trình xử lý của một background job (bulk_terminate).
  //   Response DTO   : {
  //                       id: string;
  //                       status: 'queued' | 'running' | 'completed' | 'failed';
  //                       matchedCount: number;
  //                       affectedCount: number;
  //                       failedCount: number;
  //                       progress: number;           // 0..100
  //                       errorMessage?: string;
  //                       createdAt?: string;
  //                       startedAt?: string;
  //                       completedAt?: string;
  //                    }
  //   Service method : backgroundJobService.getById(xEnvironment, id)
  //                     => Observable<ApiResponse<BackgroundJobStatusResponse>>
  pollBackgroundJob$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.pollBackgroundJob),
      switchMap(({ backgroundJobId }) => {
        const call$ = (this.processInstanceService as any).getBackgroundJob(
          this.env.current(),
          backgroundJobId
        ) as Observable<{
          data?: {
            id: string;
            status: 'queued' | 'running' | 'completed' | 'failed';
            matchedCount: number;
            affectedCount: number;
            failedCount: number;
            progress: number;
            errorMessage?: string;
          };
        }>;

        return call$.pipe(
          map((response): Action => {
            const d = response?.data;
            if (!d) {
              return ProcessInstanceListActions.pollBackgroundJobFailure({
                error: normalizeApiError(new Error('Empty response')),
              });
            }
            return ProcessInstanceListActions.pollBackgroundJobSuccess({
              backgroundJobId: d.id,
              status: d.status,
              matchedCount: d.matchedCount,
              affectedCount: d.affectedCount,
              failedCount: d.failedCount,
              progress: d.progress,
              errorMessage: d.errorMessage,
            });
          }),
          catchError(
            (error): Observable<Action> =>
              of(ProcessInstanceListActions.pollBackgroundJobFailure({ error:normalizeApiError(error)}))
          )
        );
      })
    )
  );

  // Khi job kết thúc (completed/failed) → dừng polling + refresh list
  stopPollingWhenJobEnded$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.pollBackgroundJobSuccess),
      filter(
        ({ status }) => status === 'completed' || status === 'failed'
      ),
      concatMap(() => [
        ProcessInstanceListActions.stopPollingBackgroundJob(),
        ProcessInstanceListActions.refreshList(),
      ])
    )
  );

  // ==========================================================================
  // Download Bulk Job Log
  // ==========================================================================
  // ASSUMED-CONTRACT
  //   API cần bổ sung: GET /api/v1/background-jobs/{id}/log.csv
  //   Chức năng      : Trả về file CSV log chi tiết từng instance đã xử lý trong bulk job.
  //   Response       : text/csv (blob)
  //   Service method : backgroundJobService.downloadLog(xEnvironment, id)
  //                     => Observable<HttpResponse<Blob>>
  //   Ghi chú        : Effect chỉ dispatch success/failure — việc save file dùng
  //                    Blob URL + anchor.click() ở component hoặc helper riêng.
  downloadBulkJobLog$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.downloadBulkJobLog),
      switchMap(({ backgroundJobId }) => {
        const call$ = (this.processInstanceService as any).downloadBackgroundJobLog(
          this.env.current(),
          backgroundJobId
        ) as Observable<Blob>;

        return call$.pipe(
          map((blob): Action => {
            const fileName = `bulk-terminate-${backgroundJobId}.csv`;
            this.triggerBlobDownload(blob, fileName);
            return ProcessInstanceListActions.downloadBulkJobLogSuccess({
              fileName,
            });
          }),
          catchError(
            (error): Observable<Action> =>
              of(ProcessInstanceListActions.downloadBulkJobLogFailure({ error:normalizeApiError(error)}))
          )
        );
      })
    )
  );

  // ==========================================================================
  // Export List CSV
  // ==========================================================================
  // ASSUMED-CONTRACT
  //   API cần bổ sung: GET /api/v1/process-instances/export
  //   Chức năng      : Xuất danh sách instance đang match filter ra file CSV (tối đa 10.000 dòng).
  //   Query params   : Toàn bộ field của ProcessInstanceListFilter (status[], processKey, ...)
  //   Response       : text/csv (blob)
  //   Service method : processInstanceService.exportListCsv(xEnvironment, filter)
  //                     => Observable<HttpResponse<Blob>>
  exportListCSV$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.exportListCSV),
      switchMap(({ filter: f }) => {
        const call$ = (this.processInstanceService as any).exportListCsv(
          this.env.current(),
          f
        ) as Observable<Blob>;

        return call$.pipe(
          map((blob): Action => {
            const fileName = `process-instances-${Date.now()}.csv`;
            this.triggerBlobDownload(blob, fileName);
            return ProcessInstanceListActions.exportListCSVSuccess({ fileName });
          }),
          catchError(
            (error): Observable<Action> =>
              of(ProcessInstanceListActions.exportListCSVFailure({ error:normalizeApiError(error)}))
          )
        );
      })
    )
  );

  // ==========================================================================
  // Helpers
  // ==========================================================================
  private triggerBlobDownload(blob: Blob, fileName: string): void {
    // Guard trong SSR/testing — không có window/document
    if (typeof window === 'undefined' || typeof document === 'undefined') {
      return;
    }
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = fileName;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    window.URL.revokeObjectURL(url);
  }
}
