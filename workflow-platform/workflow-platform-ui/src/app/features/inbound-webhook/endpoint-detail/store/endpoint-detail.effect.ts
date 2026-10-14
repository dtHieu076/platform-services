import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, filter, map, switchMap, tap, withLatestFrom } from 'rxjs/operators';

import { normalizeApiError } from '../../../../core/http/http-error.util';
import { ToastService } from '../../../../share/ui/toast/toast.service';
import { InboundWebhookService } from '../../services/inbound-webhook.service';
import { EndpointDetailState } from '../types/endpoint-detail.state';
import { EndpointDetailActions } from './endpoint-detail.action';
import { selectEndpointDetailState } from './endpoint-detail.reducer';

@Injectable()
export class EndpointDetailEffects {
  private readonly actions$ = inject(Actions);
  private readonly service = inject(InboundWebhookService);
  private readonly store = inject(Store<{ endpointDetail: EndpointDetailState }>);
  private readonly toast = inject(ToastService);

  // ============================================================
  // Load detail
  // ============================================================
  readonly loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(EndpointDetailActions.loadDetail, EndpointDetailActions.refreshDetail),
      withLatestFrom(this.store.select(selectEndpointDetailState)),
      switchMap(([action, state]) => {
        const id =
          action.type === EndpointDetailActions.loadDetail.type
            ? (action as ReturnType<typeof EndpointDetailActions.loadDetail>).id
            : state.endpointId;
        if (!id)
          return of(
            EndpointDetailActions.loadDetailFailure({
              error: { code: 'MISSING_ID', message: 'Endpoint id is required' },
            }),
          );
        return this.service.getById(id).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return EndpointDetailActions.loadDetailSuccess({ endpoint: res.data });
          }),
          catchError((error) => of(EndpointDetailActions.loadDetailFailure({ error: normalizeApiError(error) }))),
        );
      }),
    ),
  );

  // Load kèm stats + event log ngay khi detail thành công
  readonly loadSideDataOnDetailSuccess$ = createEffect(() =>
    this.actions$.pipe(
      ofType(EndpointDetailActions.loadDetailSuccess),
      switchMap(({ endpoint }) => [
        EndpointDetailActions.loadStats({ id: endpoint.id }),
        EndpointDetailActions.loadEvents({ id: endpoint.id }),
      ]),
    ),
  );

  // ============================================================
  // Events
  // ============================================================
  readonly loadEvents$ = createEffect(() =>
    this.actions$.pipe(
      ofType(EndpointDetailActions.loadEvents),
      withLatestFrom(this.store.select(selectEndpointDetailState)),
      switchMap(([{ id }, state]) =>
        this.service
          .listEvents(id, {
            page: state.events.filter.page,
            pageSize: state.events.filter.pageSize,
            status: state.events.filter.status,
          })
          .pipe(
            map((res) => {
              const data = res?.data;

              if (!data) {
                return EndpointDetailActions.loadEventsSuccess({ items: [], pagination: null });
              }

              const totalItems = data.totalItems ?? 0;
              const page = data.page ?? 1;
              const pageSize = data.pageSize ?? 20;

              return EndpointDetailActions.loadEventsSuccess({
                items: data.items ?? [],
                pagination: {
                  page,
                  pageSize,
                  totalItems,
                  totalPages: pageSize > 0 ? Math.ceil(totalItems / pageSize) : 0,
                },
              });
            }),
            catchError((error) => of(EndpointDetailActions.loadEventsFailure({ error: normalizeApiError(error) }))),
          ),
      ),
    ),
  );

  readonly reloadOnPagingChange$ = createEffect(() =>
    this.actions$.pipe(
      ofType(
        EndpointDetailActions.changeEventsPage,
        EndpointDetailActions.changeEventsPageSize,
        EndpointDetailActions.changeEventsStatus,
      ),
      withLatestFrom(this.store.select(selectEndpointDetailState)),
      filter(([, state]) => !!state.endpointId),
      map(([, state]) => EndpointDetailActions.loadEvents({ id: state.endpointId! })),
    ),
  );

  // ============================================================
  // Event detail modal
  // ============================================================
  readonly loadEventDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(EndpointDetailActions.openEventDetail),
      switchMap(({ endpointId, eventId }) =>
        this.service.getEventDetail(endpointId, eventId).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return EndpointDetailActions.loadEventDetailSuccess({ event: res.data });
          }),
          catchError((error) => of(EndpointDetailActions.loadEventDetailFailure({ error: normalizeApiError(error) }))),
        ),
      ),
    ),
  );

  // ============================================================
  // Stats
  // ============================================================
  readonly loadStats$ = createEffect(() =>
    this.actions$.pipe(
      ofType(EndpointDetailActions.loadStats),
      switchMap(({ id }) =>
        this.service.getStats(id).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return EndpointDetailActions.loadStatsSuccess({ stats: res.data });
          }),
          catchError((error) => of(EndpointDetailActions.loadStatsFailure({ error: normalizeApiError(error) }))),
        ),
      ),
    ),
  );

  // ============================================================
  // Test
  // ============================================================
  readonly testEndpoint$ = createEffect(() =>
    this.actions$.pipe(
      ofType(EndpointDetailActions.testEndpoint),
      switchMap(({ id }) =>
        this.service.test(id).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return EndpointDetailActions.testEndpointSuccess({ result: res.data });
          }),
          catchError((error) => of(EndpointDetailActions.testEndpointFailure({ error: normalizeApiError(error) }))),
        ),
      ),
    ),
  );

  readonly toastTestResult$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(EndpointDetailActions.testEndpointSuccess),
        tap(({ result }) => {
          if (result.triggered && result.signatureValid) {
            this.toast.success(`Test thành công (HTTP ${result.httpStatus}, ${result.responseTimeMs}ms)`);
          } else {
            this.toast.warning(
              `Test trả HTTP ${result.httpStatus} — signature ${result.signatureValid ? 'OK' : 'INVALID'}`,
            );
          }
        }),
      ),
    { dispatch: false },
  );

  readonly toastTestFailure$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(EndpointDetailActions.testEndpointFailure),
        tap(({ error }) => this.toast.error(error.message || 'Test webhook thất bại')),
      ),
    { dispatch: false },
  );

  // ============================================================
  // Rotate key
  // ============================================================
  readonly rotateKey$ = createEffect(() =>
    this.actions$.pipe(
      ofType(EndpointDetailActions.rotateKey),
      switchMap(({ id, reason }) =>
        this.service.rotateSecret(id, { reason }).pipe(
          map((res) => {
            if (!res.data) throw new Error('Empty response');
            return EndpointDetailActions.rotateKeySuccess({
              publicUrl: res.data.publicUrl,
              checksumKey: res.data.checksumKey,
              warning: res.data.warning,
            });
          }),
          catchError((error) => of(EndpointDetailActions.rotateKeyFailure({ error: normalizeApiError(error) }))),
        ),
      ),
    ),
  );

  readonly toastRotateSuccess$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(EndpointDetailActions.rotateKeySuccess),
        tap(() => this.toast.success('Đã rotate Checksum Key. Hãy copy key mới và cập nhật vào dashboard bên thứ 3.')),
      ),
    { dispatch: false },
  );

  // ============================================================
  // Enable / Disable / Delete
  // ============================================================
  readonly enable$ = createEffect(() =>
    this.actions$.pipe(
      ofType(EndpointDetailActions.enableEndpoint),
      switchMap(({ id }) =>
        this.service.enable(id).pipe(
          map(() => EndpointDetailActions.enableEndpointSuccess()),
          catchError((error) => of(EndpointDetailActions.enableEndpointFailure({ error: normalizeApiError(error) }))),
        ),
      ),
    ),
  );

  readonly disable$ = createEffect(() =>
    this.actions$.pipe(
      ofType(EndpointDetailActions.disableEndpoint),
      switchMap(({ id }) =>
        this.service.disable(id).pipe(
          map(() => EndpointDetailActions.disableEndpointSuccess()),
          catchError((error) => of(EndpointDetailActions.disableEndpointFailure({ error: normalizeApiError(error) }))),
        ),
      ),
    ),
  );

  readonly delete$ = createEffect(() =>
    this.actions$.pipe(
      ofType(EndpointDetailActions.deleteEndpoint),
      switchMap(({ id }) =>
        this.service.delete(id).pipe(
          map(() => EndpointDetailActions.deleteEndpointSuccess()),
          catchError((error) => of(EndpointDetailActions.deleteEndpointFailure({ error: normalizeApiError(error) }))),
        ),
      ),
    ),
  );

  readonly toastToggleSuccess$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(EndpointDetailActions.enableEndpointSuccess, EndpointDetailActions.disableEndpointSuccess),
        tap((action) => {
          if (action.type === EndpointDetailActions.enableEndpointSuccess.type) {
            this.toast.success('Đã bật webhook endpoint');
          } else {
            this.toast.success('Đã tắt webhook endpoint');
          }
        }),
      ),
    { dispatch: false },
  );

  readonly toastToggleFailure$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(
          EndpointDetailActions.enableEndpointFailure,
          EndpointDetailActions.disableEndpointFailure,
          EndpointDetailActions.deleteEndpointFailure,
        ),
        tap(({ error }) => this.toast.error(error.message || 'Thao tác thất bại')),
      ),
    { dispatch: false },
  );
}
