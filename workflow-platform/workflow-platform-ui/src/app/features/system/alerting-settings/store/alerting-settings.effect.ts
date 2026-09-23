import { normalizeApiError } from '../../../../core/http/http-error.util';
﻿import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { AlertingSettingsActions } from "./alerting-settings.action";
import { AlertRuleService } from "../services/alert-rule.service";
import { NotificationChannelService } from "../services/notification-channel.service";

@Injectable()
export class AlertingSettingsEffects {
  constructor(
    private actions$: Actions,
    private alertRuleService: AlertRuleService,
    private notificationChannelService: NotificationChannelService,
  ) { }

  // Alert Rules
  loadAlertRules$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.loadAlertRules),
      switchMap(() =>
        this.alertRuleService.list().pipe(
          map((response) => AlertingSettingsActions.loadAlertRulesSuccess({
                items: response.data ?? [],
                pagination: response.pagination ?? null,
              })),
          catchError((error) => of(AlertingSettingsActions.loadAlertRulesFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  createAlertRule$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.createAlertRule),
      switchMap(({ request }) =>
        this.alertRuleService.create( request).pipe(
          map((response) => AlertingSettingsActions.createAlertRuleSuccess({ response: response.data! })),
          catchError((error) => of(AlertingSettingsActions.createAlertRuleFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  updateAlertRule$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.updateAlertRule),
      switchMap(({ id, request }) =>
        this.alertRuleService.update( id, request).pipe(
          map((response) => AlertingSettingsActions.updateAlertRuleSuccess({ response: response.data! })),
          catchError((error) => of(AlertingSettingsActions.updateAlertRuleFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  deleteAlertRule$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.deleteAlertRule),
      switchMap(({ id }) =>
        this.alertRuleService.delete( id).pipe(
          map(() => AlertingSettingsActions.deleteAlertRuleSuccess({ id })),
          catchError((error) => of(AlertingSettingsActions.deleteAlertRuleFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  // Notification Channels
  loadNotificationChannels$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.loadNotificationChannels),
      switchMap(() =>
        this.notificationChannelService.list().pipe(
          map((response) => AlertingSettingsActions.loadNotificationChannelsSuccess({
                items: response.data ?? [],
                pagination: response.pagination ?? null,
              })),
          catchError((error) => of(AlertingSettingsActions.loadNotificationChannelsFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  createNotificationChannel$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.createNotificationChannel),
      switchMap(({ request }) =>
        this.notificationChannelService.create( request).pipe(
          map((response) => AlertingSettingsActions.createNotificationChannelSuccess({ response: response.data! })),
          catchError((error) => of(AlertingSettingsActions.createNotificationChannelFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  testNotificationChannel$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.testNotificationChannel),
      switchMap(({ id }) =>
        this.notificationChannelService.test( id).pipe(
          map((response) => AlertingSettingsActions.testNotificationChannelSuccess({ response: response.data! })),
          catchError((error) => of(AlertingSettingsActions.testNotificationChannelFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );
}
