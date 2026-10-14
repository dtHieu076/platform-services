import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, map, mergeMap, switchMap, tap, withLatestFrom } from 'rxjs/operators';

import { normalizeApiError } from '../../../../core/http/http-error.util';
import { ToastService } from '../../../../share/ui/toast/toast.service';
import { InboundWebhookService } from '../../services/inbound-webhook.service';
import { EndpointListState } from '../types/inbound-webhook-list.state';
import { InboundWebhookListActions } from './inbound-webhook-list.action';
import { selectInboundWebhookListState } from './inbound-webhook-list.reducer';

@Injectable()
export class EndpointListEffects {
  private readonly actions$ = inject(Actions);
  private readonly service = inject(InboundWebhookService);
  private readonly store = inject(Store<{ inboundWebhookList: EndpointListState }>);
  private readonly toast = inject(ToastService);

  // ============================================================
  // Load list
  // ============================================================
  readonly loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(InboundWebhookListActions.loadList),
      withLatestFrom(this.store.select(selectInboundWebhookListState)),
      switchMap(([{ filter }, state]) => {
        const merged = { ...state.filter, ...filter };
        return this.service
          .list({
            page: merged.page,
            pageSize: merged.pageSize,
            search: merged.search,
            provider: merged.provider,
            enabled: merged.enabled,
            sortBy: merged.sortBy,
            sortDir: merged.sortDir,
          })
          .pipe(
            map((response) => {
              const data = response?.data;

              // Nếu không có data → trả mảng rỗng, không crash
              if (!data) {
                return InboundWebhookListActions.loadListSuccess({
                  items: [],
                  pagination: null,
                });
              }

              // Backend: { data: { items, totalItems, page, pageSize } }
              const totalItems = data.totalItems ?? 0;
              const page = data.page ?? 1;
              const pageSize = data.pageSize ?? 20;
              const totalPages = pageSize > 0 ? Math.ceil(totalItems / pageSize) : 0;

              return InboundWebhookListActions.loadListSuccess({
                items: data.items ?? [],
                pagination: {
                  page,
                  pageSize,
                  totalItems,
                  totalPages,
                },
              });
            }),
            catchError((error) => of(InboundWebhookListActions.loadListFailure({ error: normalizeApiError(error) }))),
          );
      }),
    ),
  );

  readonly refresh$ = createEffect(() =>
    this.actions$.pipe(
      ofType(InboundWebhookListActions.refresh),
      // ✅ fix: bổ sung { filter: {} }
      map(() => InboundWebhookListActions.loadList({ filter: {} })),
    ),
  );

  // ============================================================
  // Row actions
  // ============================================================
  readonly enable$ = createEffect(() =>
    this.actions$.pipe(
      ofType(InboundWebhookListActions.enableEndpoint),
      mergeMap(({ id }) =>
        this.service.enable(id).pipe(
          map(() => InboundWebhookListActions.enableEndpointSuccess({ id })),
          catchError((error) =>
            of(
              InboundWebhookListActions.enableEndpointFailure({
                id,
                error: normalizeApiError(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  readonly disable$ = createEffect(() =>
    this.actions$.pipe(
      ofType(InboundWebhookListActions.disableEndpoint),
      mergeMap(({ id }) =>
        this.service.disable(id).pipe(
          map(() => InboundWebhookListActions.disableEndpointSuccess({ id })),
          catchError((error) =>
            of(
              InboundWebhookListActions.disableEndpointFailure({
                id,
                error: normalizeApiError(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  readonly delete$ = createEffect(() =>
    this.actions$.pipe(
      ofType(InboundWebhookListActions.deleteEndpoint),
      mergeMap(({ id }) =>
        this.service.delete(id).pipe(
          map(() => InboundWebhookListActions.deleteEndpointSuccess({ id })),
          catchError((error) =>
            of(
              InboundWebhookListActions.deleteEndpointFailure({
                id,
                error: normalizeApiError(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  // ============================================================
  // Toast
  // ============================================================
  readonly toastSuccess$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(
          InboundWebhookListActions.enableEndpointSuccess,
          InboundWebhookListActions.disableEndpointSuccess,
          InboundWebhookListActions.deleteEndpointSuccess,
        ),
        tap((action) => {
          if (action.type === InboundWebhookListActions.enableEndpointSuccess.type) {
            this.toast.success('Đã bật webhook endpoint');
          } else if (action.type === InboundWebhookListActions.disableEndpointSuccess.type) {
            this.toast.success('Đã tắt webhook endpoint');
          } else {
            this.toast.success('Đã xóa webhook endpoint');
          }
        }),
      ),
    { dispatch: false },
  );

  readonly toastFailure$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(
          InboundWebhookListActions.enableEndpointFailure,
          InboundWebhookListActions.disableEndpointFailure,
          InboundWebhookListActions.deleteEndpointFailure,
        ),
        tap(({ error }) => {
          this.toast.error(error?.message || 'Thao tác thất bại');
        }),
      ),
    { dispatch: false },
  );
}
