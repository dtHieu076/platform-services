import { Injectable, inject } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { ProvidersService } from '../services/providers.service';
import { ProviderActions } from './providers.actions';
import { catchError, map, mergeMap, of } from 'rxjs';

@Injectable()
export class ProvidersEffects {
  private actions$ = inject(Actions);
  private providersService = inject(ProvidersService);

  loadProviders$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProviderActions.loadProviders),
      mergeMap(() =>
        this.providersService.getProviders().pipe(
          map(providers => ProviderActions.loadProvidersSuccess({ providers })),
          catchError(err => of(ProviderActions.loadProvidersFailure({ error: err.message || 'Failed to load providers' })))
        )
      )
    )
  );

  registerProvider$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProviderActions.registerProvider),
      mergeMap(({ payload }) =>
        this.providersService.register(payload).pipe(
          map(provider => ProviderActions.registerProviderSuccess({ provider })),
          catchError(err => of(ProviderActions.registerProviderFailure({ error: err.message || 'Failed to register provider' })))
        )
      )
    )
  );

  regenerateKey$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProviderActions.regenerateKey),
      mergeMap(({ id }) =>
        this.providersService.regenerateKey(id).pipe(
          map(res => ProviderActions.regenerateKeySuccess({ id, apiKey: res.apiKey, apiKeyPrefix: res.apiKeyPrefix })),
          catchError(err => of(ProviderActions.regenerateKeyFailure({ error: err.message || 'Failed to regenerate key' })))
        )
      )
    )
  );
}
