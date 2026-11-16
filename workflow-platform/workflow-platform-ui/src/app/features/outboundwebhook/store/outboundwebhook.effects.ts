import { HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { catchError, map, mergeMap, of, switchMap, tap } from 'rxjs';
import { OutboundWebhookError } from '../models/outboundwebhook.model';
import { OutboundWebhookService } from '../services/outboundwebhook.service';
import { OutboundWebhookActions } from './outboundwebhook.actions';
import { Router } from '@angular/router';
import { ToastService } from '../../../share/ui/toast/toast.service';
@Injectable()
export class OutboundWebhookEffects {
  private readonly actions$ = inject(Actions);
  private readonly service = inject(OutboundWebhookService);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);
  // ===========================================================================
  // Endpoints
  // ===========================================================================
  readonly loadEndpoints$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.loadEndpoints),
      switchMap(({ query }) =>
        this.service.listEndpoints(query).pipe(
          map((response) =>
            OutboundWebhookActions.loadEndpointsSuccess({
              response,
              query,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.loadEndpointsFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly loadEndpoint$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.loadEndpoint),
      switchMap(({ endpointId }) =>
        this.service.getEndpoint(endpointId).pipe(
          map((endpoint) =>
            OutboundWebhookActions.loadEndpointSuccess({
              endpoint,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.loadEndpointFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly createEndpoint$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.createEndpoint),
      mergeMap(({ request }) =>
        this.service.createEndpoint(request).pipe(
          map((response) =>
            OutboundWebhookActions.createEndpointSuccess({
              response,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.createEndpointFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly updateEndpoint$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.updateEndpoint),
      mergeMap(({ endpointId, request }) =>
        this.service.updateEndpoint(endpointId, request).pipe(
          map((endpoint) =>
            OutboundWebhookActions.updateEndpointSuccess({
              endpoint,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.updateEndpointFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly pauseEndpoint$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.pauseEndpoint),
      mergeMap(({ endpointId }) =>
        this.service.pauseEndpoint(endpointId).pipe(
          map(() =>
            OutboundWebhookActions.pauseEndpointSuccess({
              endpointId,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.pauseEndpointFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly activateEndpoint$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.activateEndpoint),
      mergeMap(({ endpointId }) =>
        this.service.activateEndpoint(endpointId).pipe(
          map(() =>
            OutboundWebhookActions.activateEndpointSuccess({
              endpointId,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.activateEndpointFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly deleteEndpoint$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.deleteEndpoint),
      mergeMap(({ endpointId }) =>
        this.service.deleteEndpoint(endpointId).pipe(
          map(() =>
            OutboundWebhookActions.deleteEndpointSuccess({
              endpointId,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.deleteEndpointFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly testEndpoint$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.testEndpoint),
      mergeMap(({ endpointId, request }) =>
        this.service.testEndpoint(endpointId, request).pipe(
          map((result) =>
            OutboundWebhookActions.testEndpointSuccess({
              result,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.testEndpointFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly rotateEndpointSecret$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.rotateEndpointSecret),
      mergeMap(({ endpointId, request }) =>
        this.service.rotateEndpointSecret(endpointId, request).pipe(
          map((response) =>
            OutboundWebhookActions.rotateEndpointSecretSuccess({
              response,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.rotateEndpointSecretFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  // ===========================================================================
  // Subscriptions
  // ===========================================================================
  readonly loadSubscriptions$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.loadSubscriptions),
      switchMap(({ query }) =>
        this.service.listSubscriptions(query).pipe(
          map((response) =>
            OutboundWebhookActions.loadSubscriptionsSuccess({
              response,
              query,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.loadSubscriptionsFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly loadSubscription$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.loadSubscription),
      switchMap(({ subscriptionId }) =>
        this.service.getSubscription(subscriptionId).pipe(
          map((subscription) =>
            OutboundWebhookActions.loadSubscriptionSuccess({
              subscription,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.loadSubscriptionFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly createSubscription$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.createSubscription),
      mergeMap(({ request }) =>
        this.service.createSubscription(request).pipe(
          map((subscription) =>
            OutboundWebhookActions.createSubscriptionSuccess({
              subscription,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.createSubscriptionFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly updateSubscription$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.updateSubscription),
      mergeMap(({ subscriptionId, request }) =>
        this.service.updateSubscription(subscriptionId, request).pipe(
          map((subscription) =>
            OutboundWebhookActions.updateSubscriptionSuccess({
              subscription,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.updateSubscriptionFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly pauseSubscription$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.pauseSubscription),
      mergeMap(({ subscriptionId }) =>
        this.service.pauseSubscription(subscriptionId).pipe(
          map(() =>
            OutboundWebhookActions.pauseSubscriptionSuccess({
              subscriptionId,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.pauseSubscriptionFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly activateSubscription$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.activateSubscription),
      mergeMap(({ subscriptionId }) =>
        this.service.activateSubscription(subscriptionId).pipe(
          map(() =>
            OutboundWebhookActions.activateSubscriptionSuccess({
              subscriptionId,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.activateSubscriptionFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly deleteSubscription$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.deleteSubscription),
      mergeMap(({ subscriptionId }) =>
        this.service.deleteSubscription(subscriptionId).pipe(
          map(() =>
            OutboundWebhookActions.deleteSubscriptionSuccess({
              subscriptionId,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.deleteSubscriptionFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly testSubscriptionMatch$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.testSubscriptionMatch),
      mergeMap(({ subscriptionId, request }) =>
        this.service.testSubscriptionMatch(subscriptionId, request).pipe(
          map((result) =>
            OutboundWebhookActions.testSubscriptionMatchSuccess({
              result,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.testSubscriptionMatchFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  // ===========================================================================
  // Delivery attempts and dead letters
  // ===========================================================================
  readonly loadAttempts$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.loadAttempts),
      switchMap(({ endpointId, query }) =>
        this.service.listAttempts(endpointId, query).pipe(
          map((response) =>
            OutboundWebhookActions.loadAttemptsSuccess({
              response,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.loadAttemptsFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly loadDeadLetters$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.loadDeadLetters),
      switchMap(({ endpointId, query }) =>
        this.service.listDeadLetters(endpointId, query).pipe(
          map((response) =>
            OutboundWebhookActions.loadDeadLettersSuccess({
              response,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.loadDeadLettersFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly replayEvent$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.replayEvent),
      mergeMap(({ eventId, request }) =>
        this.service.replayEvent(eventId, request).pipe(
          map(() =>
            OutboundWebhookActions.replayEventSuccess({
              eventId,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.replayEventFailure({
                eventId,
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  // ===========================================================================
  // Metrics, overview and event catalog
  // ===========================================================================
  readonly loadMetrics$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.loadMetrics),
      switchMap(({ endpointId }) =>
        this.service.getEndpointMetrics(endpointId).pipe(
          map((metrics) =>
            OutboundWebhookActions.loadMetricsSuccess({
              metrics,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.loadMetricsFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly loadOverview$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.loadOverview),
      switchMap(() =>
        this.service.getOverview().pipe(
          map((overview) =>
            OutboundWebhookActions.loadOverviewSuccess({
              overview,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.loadOverviewFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly loadEventTypes$ = createEffect(() =>
    this.actions$.pipe(
      ofType(OutboundWebhookActions.loadEventTypes),
      switchMap(() =>
        this.service.listEventTypes().pipe(
          map((eventTypes) =>
            OutboundWebhookActions.loadEventTypesSuccess({
              eventTypes,
            }),
          ),
          catchError((error: unknown) =>
            of(
              OutboundWebhookActions.loadEventTypesFailure({
                error: this.error(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  // ===========================================================================
  // Error mapping
  // ===========================================================================
  private error(value: unknown): OutboundWebhookError {
    if (value instanceof HttpErrorResponse) {
      const body =
        value.error !== null && typeof value.error === 'object' && !Array.isArray(value.error)
          ? (value.error as Record<string, unknown>)
          : null;
      return {
        code: typeof body?.['code'] === 'string' ? body['code'] : null,
        message:
          typeof body?.['message'] === 'string' ? body['message'] : value.message || 'Không thể hoàn thành yêu cầu.',
        status: value.status || null,
        details: body,
      };
    }
    return {
      code: null,
      message: value instanceof Error ? value.message : 'Không thể hoàn thành yêu cầu.',
      status: null,
      details: null,
    };
  }
  readonly deleteSubscriptionSuccess$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(OutboundWebhookActions.deleteSubscriptionSuccess),
        tap(() => {
          this.toast.success('Đã xóa quy tắc gửi!');
          void this.router.navigate(['/outboundwebhook/subscriptions']);
        }),
      ),
    { dispatch: false },
  );
  readonly subscriptionFailure$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(
          OutboundWebhookActions.createSubscriptionFailure,
          OutboundWebhookActions.updateSubscriptionFailure,
          OutboundWebhookActions.deleteSubscriptionFailure,
        ),
        tap(({ error }) => {
          this.toast.error(error.message || 'Thao tác quy tắc gửi thất bại!');
        }),
      ),
    { dispatch: false },
  );
}
