import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { AlertingSettingsActions } from "./alerting-settings.action";
import { AlertRuleService, NotificationChannelService } from "../../../../core/api";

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
        this.alertRuleService.alertRuleList("dev").pipe(
          map((response) => AlertingSettingsActions.loadAlertRulesSuccess({ response })),
          catchError((error) => of(AlertingSettingsActions.loadAlertRulesFailure({ error }))),
        ),
      ),
    ),
  );

  createAlertRule$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.createAlertRule),
      switchMap(({ request }) =>
        this.alertRuleService.alertRuleCreate("dev", request).pipe(
          map((response) => AlertingSettingsActions.createAlertRuleSuccess({ response: response.data! })),
          catchError((error) => of(AlertingSettingsActions.createAlertRuleFailure({ error }))),
        ),
      ),
    ),
  );

  updateAlertRule$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.updateAlertRule),
      switchMap(({ id, request }) =>
        this.alertRuleService.alertRuleUpdate("dev", id, request).pipe(
          map((response) => AlertingSettingsActions.updateAlertRuleSuccess({ response: response.data! })),
          catchError((error) => of(AlertingSettingsActions.updateAlertRuleFailure({ error }))),
        ),
      ),
    ),
  );

  deleteAlertRule$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.deleteAlertRule),
      switchMap(({ id }) =>
        this.alertRuleService.alertRuleDelete("dev", id).pipe(
          map(() => AlertingSettingsActions.deleteAlertRuleSuccess({ id })),
          catchError((error) => of(AlertingSettingsActions.deleteAlertRuleFailure({ error }))),
        ),
      ),
    ),
  );

  // Notification Channels
  loadNotificationChannels$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.loadNotificationChannels),
      switchMap(() =>
        this.notificationChannelService.notificationChannelList("dev").pipe(
          map((response) => AlertingSettingsActions.loadNotificationChannelsSuccess({ response })),
          catchError((error) => of(AlertingSettingsActions.loadNotificationChannelsFailure({ error }))),
        ),
      ),
    ),
  );

  createNotificationChannel$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.createNotificationChannel),
      switchMap(({ request }) =>
        this.notificationChannelService.notificationChannelCreate("dev", request).pipe(
          map((response) => AlertingSettingsActions.createNotificationChannelSuccess({ response: response.data! })),
          catchError((error) => of(AlertingSettingsActions.createNotificationChannelFailure({ error }))),
        ),
      ),
    ),
  );

  testNotificationChannel$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.testNotificationChannel),
      switchMap(({ id }) =>
        this.notificationChannelService.notificationChannelTest("dev", id).pipe(
          map((response) => AlertingSettingsActions.testNotificationChannelSuccess({ response: response.data! })),
          catchError((error) => of(AlertingSettingsActions.testNotificationChannelFailure({ error }))),
        ),
      ),
    ),
  );
}
