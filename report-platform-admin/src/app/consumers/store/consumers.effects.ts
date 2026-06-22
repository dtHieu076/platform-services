import { Injectable, inject } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { ConsumersService } from '../services/consumers.service';
import { ConsumerActions } from './consumers.actions';
import { catchError, map, mergeMap, of } from 'rxjs';

@Injectable()
export class ConsumersEffects {
  private actions$ = inject(Actions);
  private consumersService = inject(ConsumersService);

  loadConsumers$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ConsumerActions.loadConsumers),
      mergeMap(() =>
        this.consumersService.getConsumers().pipe(
          map(consumers => ConsumerActions.loadConsumersSuccess({ consumers })),
          catchError(err => of(ConsumerActions.loadConsumersFailure({ error: err.message || 'Failed to load consumers' })))
        )
      )
    )
  );

  registerConsumer$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ConsumerActions.registerConsumer),
      mergeMap(({ payload }) =>
        this.consumersService.register(payload).pipe(
          map(consumer => ConsumerActions.registerConsumerSuccess({ consumer })),
          catchError(err => of(ConsumerActions.registerConsumerFailure({ error: err.message || 'Failed to register consumer' })))
        )
      )
    )
  );

  regenerateKey$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ConsumerActions.regenerateKey),
      mergeMap(({ id }) =>
        this.consumersService.regenerateKey(id).pipe(
          map(res => ConsumerActions.regenerateKeySuccess({ id, apiKey: res.apiKey, apiKeyPrefix: res.apiKeyPrefix })),
          catchError(err => of(ConsumerActions.regenerateKeyFailure({ error: err.message || 'Failed to regenerate key' })))
        )
      )
    )
  );
}
