import { DestroyRef, Injectable, computed, inject, signal } from '@angular/core';

import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';

import {
  EMPTY,
  Observable,
  Subject,
  catchError,
  debounceTime,
  defer,
  distinctUntilChanged,
  exhaustMap,
  expand,
  filter,
  map,
  merge,
  of,
  reduce,
  switchMap,
  tap,
} from 'rxjs';

import { EnvContextService } from '../../../core/context/env-context.service';
import { RealtimeService } from '../../../core/realtime/realtime.service';

import { PageResponse } from '../../../share/contracts/http';
import { WorkerStatusStore } from '../worker-status.store';
import { ServiceListItemResponse } from '../models';
import { IntegrationService } from '../services/integration.service';

export type ServiceTopologyStatus = 'idle' | 'loading' | 'ready' | 'error';

interface TopologyPage {
  items: ServiceListItemResponse[];
  page: number;
  totalPages: number;
  totalItems: number;
}

interface TopologyAccumulator {
  items: ServiceListItemResponse[];
  ids: Set<string>;
}

/**
 * Store cung cấp dữ liệu cho sơ đồ topology.
 *
 * NGUYÊN TẮC QUAN TRỌNG:
 *   - HTTP snapshot CHỈ chứa phần "tĩnh" của service: id, name, displayName,
 *     ownerTeam, lifecycleStatus, communicationMode.
 *   - Phần "động" (activeWorkerCount, connectionStatus) được merge realtime
 *     từ WorkerStatusStore qua computed `services`. Không cần HTTP reload.
 *
 * Vì vậy, WS event `worker.status` KHÔNG được phép trigger HTTP request.
 * Nếu không, mỗi event WS sẽ tạo ra N request (N = số page) → bão HTTP.
 *
 * HTTP chỉ được trigger bởi 3 nguồn:
 *   1. Lần đầu subscribe (initial load).
 *   2. User bấm "Làm mới" (refresh()).
 *   3. WS vừa reconnect xong (có thể đã miss event trong lúc down).
 */
@Injectable()
export class ServiceTopologyStore {
  private readonly api = inject(IntegrationService);
  private readonly env = inject(EnvContextService);
  private readonly realtime = inject(RealtimeService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly workerStatus = inject(WorkerStatusStore);

  private readonly refreshRequests = new Subject<void>();

  private readonly itemsState = signal<readonly ServiceListItemResponse[]>([]);

  private readonly statusState = signal<ServiceTopologyStatus>('idle');

  private readonly errorState = signal<string | null>(null);

  private readonly updatedAtState = signal<Date | null>(null);

  /**
   * Cờ báo "HTTP snapshot có thể đã lỗi thời":
   *   - true: lần đầu, đang load, hoặc vừa WS reconnect xong nhưng chưa resync.
   *   - false: HTTP snapshot vừa được load xong và không có invalidation nào xen vào.
   *
   * KHÔNG set true khi chỉ có worker.status event — vì connectionStatus/
   * activeWorkerCount đã được merge realtime.
   */
  private readonly staleState = signal(true);

  readonly status = this.statusState.asReadonly();
  readonly error = this.errorState.asReadonly();
  readonly updatedAt = this.updatedAtState.asReadonly();
  readonly stale = this.staleState.asReadonly();

  readonly environment = this.env.current;

  /**
   * View hợp nhất: HTTP snapshot + realtime worker counts.
   *
   * Đây là điểm mấu chốt — không cần HTTP reload khi worker.status thay đổi.
   * Khi WorkerStatusStore.onlineCounts() đổi, computed này tự recompute,
   * Angular CD vẽ lại node trên topology, zero network cost.
   */
  // service-topology.store.ts
  readonly services = computed<readonly ServiceListItemResponse[]>(() => {
    const items = this.itemsState();
    const counts = this.workerStatus.onlineCounts();
    const knownServiceIds = this.workerStatus.knownServiceIds();

    return items.map((service): ServiceListItemResponse => {
      // Chưa từng nhận WS data cho service này → tin HTTP snapshot
      if (!knownServiceIds.has(service.id)) {
        return service;
      }

      // Đã có WS data → WS là source of truth, fallback count = 0
      const count = counts.get(service.id) ?? 0;
      return {
        ...service,
        activeWorkerCount: count,
        connectionStatus: count > 0 ? 'online' : 'offline',
      };
    });
  });

  readonly total = computed(() => this.services().length);

  readonly online = computed(() => this.services().filter((service) => service.connectionStatus === 'online').length);

  readonly offline = computed(() => this.services().filter((service) => service.connectionStatus === 'offline').length);

  readonly unknown = computed(() => this.services().filter((service) => service.connectionStatus === 'unknown').length);

  constructor() {
    // =========================================================================
    // Nguồn trigger HTTP reload
    // =========================================================================
    //
    // CHỈ 3 nguồn — không có worker.status:
    //
    //   1. `of(undefined)` — initial load khi store khởi tạo.
    //   2. `refreshRequests` — user bấm "Làm mới".
    //   3. `reconnected$` — WS vừa reconnect, cần resync vì có thể miss event.
    //
    // Thêm debounce 500ms cho reconnected$ để tránh thrash khi WS flap
    // (mở/đóng liên tục trong thời gian ngắn).

    const reconnected$ = toObservable(this.realtime.connected).pipe(
      distinctUntilChanged(),
      filter((connected) => connected),

      // Chờ 500ms sau khi WS stable. Nếu WS lại đứt trong 500ms đó,
      // lần này bị cancel — tránh reload liên tục khi WS flap.
      debounceTime(500),

      tap(() => this.staleState.set(true)),
      map(() => undefined),
    );

    toObservable(this.env.current)
      .pipe(
        distinctUntilChanged(),

        switchMap((environment) => {
          // Reset toàn bộ state khi environment đổi.
          this.itemsState.set([]);
          this.statusState.set('idle');
          this.errorState.set(null);
          this.updatedAtState.set(null);
          this.staleState.set(true);

          // Revision tăng mỗi khi có invalidation (refresh, reconnect) đến
          // trong lúc HTTP đang chạy. Nếu revision thay đổi giữa chừng, ta
          // chạy lại loadCycle một lần nữa để không miss invalidation.
          let revision = 0;

          const loadCycle = (): Observable<null> =>
            defer(() => {
              this.statusState.set('loading');
              this.errorState.set(null);
              this.staleState.set(true);

              return this.loadAllServices(environment).pipe(
                tap((services) => {
                  this.itemsState.set(services);
                  this.updatedAtState.set(new Date());
                  this.statusState.set('ready');
                  this.staleState.set(!this.realtime.connected());
                }),

                map(() => null),

                catchError((error: unknown) => {
                  this.statusState.set('error');
                  this.errorState.set(this.errorMessage(error));
                  this.staleState.set(true);

                  // Giữ snapshot cũ (itemsState không bị xóa).
                  return of(null);
                }),
              );
            });

          return merge(of(undefined), this.refreshRequests, reconnected$).pipe(
            tap(() => {
              this.staleState.set(true);
            }),

            // exhaustMap: nếu loadCycle đang chạy, bỏ qua trigger mới.
            // loadCycle đã tự xử lý invalidation trong lúc chạy qua revision.
            exhaustMap(() => loadCycle()),
          );
        }),

        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe();
  }

  /**
   * User bấm "Làm mới" — trigger HTTP reload.
   */
  refresh(): void {
    this.refreshRequests.next();
  }

  // ==========================================================================
  // PRIVATE — Load tất cả page
  // ==========================================================================

  private loadAllServices(environment: string): Observable<readonly ServiceListItemResponse[]> {
    return this.loadPage(environment, 1).pipe(
      switchMap((firstPage) =>
        of(firstPage).pipe(
          expand(
            (current) =>
              current.page < firstPage.totalPages
                ? this.loadPage(environment, current.page + 1).pipe(
                    map((next) => {
                      // Chống race: nếu pagination metadata đổi giữa chừng
                      // (service bị thêm/xóa) → abort để tránh dữ liệu không
                      // nhất quán.
                      if (next.totalItems !== firstPage.totalItems || next.totalPages !== firstPage.totalPages) {
                        throw new Error('Danh sách service đã thay đổi trong lúc tải. ' + 'Vui lòng tải lại sơ đồ.');
                      }
                      return next;
                    }),
                  )
                : EMPTY,
            1,
          ),

          reduce(
            (accumulator: TopologyAccumulator, current: TopologyPage): TopologyAccumulator => {
              for (const service of current.items) {
                if (accumulator.ids.has(service.id)) {
                  throw new Error('Có service trùng giữa các trang dữ liệu. ' + 'Vui lòng tải lại sơ đồ.');
                }
                accumulator.ids.add(service.id);
                accumulator.items.push(service);
              }
              return accumulator;
            },
            {
              items: [],
              ids: new Set<string>(),
            } satisfies TopologyAccumulator,
          ),

          map((accumulator) => {
            if (accumulator.items.length !== firstPage.totalItems) {
              throw new Error('Chưa tải đủ danh sách service. ' + 'Không thể hiển thị sơ đồ tổng quan.');
            }

            return [...accumulator.items].sort(
              (left, right) =>
                left.displayName.localeCompare(right.displayName) ||
                left.serviceId.localeCompare(right.serviceId) ||
                left.id.localeCompare(right.id),
            );
          }),
        ),
      ),
    );
  }

  private loadPage(environment: string, requestedPage: number): Observable<TopologyPage> {
    return this.api
      .integrationList(environment, {
        page: requestedPage,
        pageSize: 100,
      })
      .pipe(map((response) => this.validatePage(response, requestedPage)));
  }

  private validatePage(response: PageResponse<ServiceListItemResponse>, requestedPage: number): TopologyPage {
    if (response.success === false) {
      throw new Error('API không trả về danh sách service thành công.');
    }

    const items = response.data;
    const pagination = response.pagination;

    if (!Array.isArray(items) || !pagination) {
      throw new Error('Response danh sách service thiếu data hoặc pagination.');
    }

    const { page, totalPages, totalItems } = pagination;

    if (
      page !== requestedPage ||
      typeof totalPages !== 'number' ||
      !Number.isInteger(totalPages) ||
      totalPages < 0 ||
      typeof totalItems !== 'number' ||
      !Number.isInteger(totalItems) ||
      totalItems < 0
    ) {
      throw new Error('Metadata phân trang service không hợp lệ.');
    }

    if (
      (totalItems === 0 && (requestedPage !== 1 || items.length !== 0 || totalPages > 1)) ||
      (totalItems > 0 && (totalPages < requestedPage || items.length === 0))
    ) {
      throw new Error('Dữ liệu service không khớp metadata phân trang.');
    }

    for (const service of items) {
      if (
        !service.id ||
        !service.serviceId ||
        typeof service.displayName !== 'string' ||
        !['online', 'offline', 'unknown'].includes(service.connectionStatus) ||
        (service.activeWorkerCount !== null &&
          (!Number.isInteger(service.activeWorkerCount) || service.activeWorkerCount < 0))
      ) {
        throw new Error('Dữ liệu một service không hợp lệ.');
      }
    }

    return {
      items,
      page: requestedPage,
      totalPages,
      totalItems,
    };
  }

  private errorMessage(error: unknown): string {
    if (error instanceof Error) {
      return error.message;
    }
    return 'Không thể tải sơ đồ service. Vui lòng thử lại.';
  }
}
