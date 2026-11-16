import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, map, switchMap, withLatestFrom } from 'rxjs/operators';

import { normalizeApiError } from '../../../../core/http/http-error.util';
import { SelfhealingConfigService } from '../../services/selfhealing-config.service';
import { SelfhealingConfigActions } from './selfhealing-config.action';
import { selectSelfhealingConfigState } from './selfhealing-config.reducer';
import type { SelfhealingConfigState } from '../types/selfhealing-config.state';

@Injectable()
export class SelfhealingConfigEffects {
  private readonly actions$ = inject(Actions);
  private readonly store = inject(Store<{ selfhealingConfig: SelfhealingConfigState }>);
  private readonly api = inject(SelfhealingConfigService);

  readonly loadConfig$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SelfhealingConfigActions.loadConfig),
      switchMap(() =>
        this.api.getConfig().pipe(
          map(({ data }) => {
            if (!data) {
              return SelfhealingConfigActions.loadConfigFailure({
                error: { code: 'EMPTY', message: 'Config response empty' },
              });
            }
            return SelfhealingConfigActions.loadConfigSuccess({ config: data });
          }),
          catchError((err) =>
            of(
              SelfhealingConfigActions.loadConfigFailure({
                error: normalizeApiError(err),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly loadAutonomyProgression$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SelfhealingConfigActions.loadAutonomyProgression),
      switchMap(() =>
        this.api.getAutonomyProgression().pipe(
          map((progression) => {
            if (!progression) throw new Error('Empty progression');
            return SelfhealingConfigActions.loadAutonomyProgressionSuccess({ progression });
          }),
          catchError((err) =>
            of(
              SelfhealingConfigActions.loadAutonomyProgressionFailure({
                error: normalizeApiError(err),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  readonly updateAutonomyLevel$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SelfhealingConfigActions.updateAutonomyLevel),
      switchMap(({ level }) =>
        this.api.updateAutonomyLevel(level).pipe(
          map((progression) => SelfhealingConfigActions.updateAutonomyLevelSuccess({ progression })),
          catchError((err) =>
            of(
              SelfhealingConfigActions.updateAutonomyLevelFailure({
                error: normalizeApiError(err),
              }),
            ),
          ),
        ),
      ),
    ),
  );
  // ─── Provider CRUD ────────────────────────────────────────────

  readonly createProvider$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SelfhealingConfigActions.createProvider),
      switchMap(({ payload }) =>
        this.api.createProvider(payload).pipe(
          switchMap((provider) =>
            // Tự activate nếu chưa có active nào (BE cũng tự làm, đây là lớp phòng hờ)
            of(SelfhealingConfigActions.createProviderSuccess({ provider }), SelfhealingConfigActions.loadConfig()),
          ),
          catchError((err) =>
            of(
              SelfhealingConfigActions.createProviderFailure({
                error: normalizeApiError(err),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  readonly updateProvider$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SelfhealingConfigActions.updateProvider),
      switchMap(({ id, payload }) =>
        this.api.updateProvider(id, payload).pipe(
          map((provider) => SelfhealingConfigActions.updateProviderSuccess({ provider })),
          catchError((err) =>
            of(
              SelfhealingConfigActions.updateProviderFailure({
                error: normalizeApiError(err),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  readonly deleteProvider$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SelfhealingConfigActions.deleteProvider),
      switchMap(({ id }) =>
        this.api.deleteProvider(id).pipe(
          map(() => SelfhealingConfigActions.deleteProviderSuccess({ id })),
          catchError((err) =>
            of(
              SelfhealingConfigActions.deleteProviderFailure({
                error: normalizeApiError(err),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  readonly activateProvider$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SelfhealingConfigActions.activateProvider),
      switchMap(({ id }) =>
        this.api.activateProvider(id).pipe(
          map((provider) => SelfhealingConfigActions.activateProviderSuccess({ provider })),
          catchError((err) =>
            of(
              SelfhealingConfigActions.activateProviderFailure({
                error: normalizeApiError(err),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  // ─── Test connection ─────────────────────────────────────────

  readonly testLlm$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SelfhealingConfigActions.testLlmConnection),
      switchMap(({ adhoc }) =>
        this.api.testConnection(adhoc).pipe(
          map((result) =>
            result.success
              ? SelfhealingConfigActions.testLlmConnectionSuccess({ result })
              : SelfhealingConfigActions.testLlmConnectionFailure({
                  error: {
                    code: 'LLM_TEST_FAILED',
                    message: result.errorMessage ?? 'Connection failed',
                  },
                }),
          ),
          catchError((err) =>
            of(
              SelfhealingConfigActions.testLlmConnectionFailure({
                error: normalizeApiError(err),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  // ─── Policy / Redaction / Flag (1.7) ─────────────────────────

  readonly savePolicy$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SelfhealingConfigActions.savePolicy),
      switchMap(({ payload }) =>
        this.api.updatePolicy(payload).pipe(
          map((policy) => SelfhealingConfigActions.savePolicySuccess({ policy })),
          catchError((err) =>
            of(
              SelfhealingConfigActions.savePolicyFailure({
                error: normalizeApiError(err),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  readonly saveRedaction$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SelfhealingConfigActions.saveRedaction),
      switchMap(({ payload }) =>
        this.api.updateRedaction(payload).pipe(
          map((redaction) => SelfhealingConfigActions.saveRedactionSuccess({ redaction })),
          catchError((err) =>
            of(
              SelfhealingConfigActions.saveRedactionFailure({
                error: normalizeApiError(err),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  readonly saveFeatureFlag$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SelfhealingConfigActions.saveFeatureFlag),
      switchMap(({ payload }) =>
        this.api.updateFeatureFlag(payload).pipe(
          map((featureFlag) => SelfhealingConfigActions.saveFeatureFlagSuccess({ featureFlag })),
          catchError((err) =>
            of(
              SelfhealingConfigActions.saveFeatureFlagFailure({
                error: normalizeApiError(err),
              }),
            ),
          ),
        ),
      ),
    ),
  );
}
