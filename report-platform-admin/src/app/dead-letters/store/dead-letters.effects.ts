import { Injectable, inject } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { DeadLettersService } from '../services/dead-letters.service';
import { DeadLettersActions } from './dead-letters.actions';
import { catchError, map, mergeMap, of } from 'rxjs';

@Injectable()
export class DeadLettersEffects {
  private actions$ = inject(Actions);
  private dlqService = inject(DeadLettersService);

  loadRecords$ = createEffect(() =>
    this.actions$.pipe(
      ofType(DeadLettersActions.loadRecords),
      mergeMap(() =>
        this.dlqService.getDLQ().pipe(
          map(records => DeadLettersActions.loadRecordsSuccess({ records })),
          catchError(err => of(DeadLettersActions.loadRecordsFailure({ error: err.message || 'Failed to load DLQ records' })))
        )
      )
    )
  );

  retryRecord$ = createEffect(() =>
    this.actions$.pipe(
      ofType(DeadLettersActions.retryRecord),
      mergeMap(({ id }) =>
        this.dlqService.retry(id).pipe(
          map(() => DeadLettersActions.retryRecordSuccess({ id })),
          catchError(err => of(DeadLettersActions.retryRecordFailure({ error: err.message || 'Retry task failed' })))
        )
      )
    )
  );

  discardRecord$ = createEffect(() =>
    this.actions$.pipe(
      ofType(DeadLettersActions.discardRecord),
      mergeMap(({ id, reason }) =>
        this.dlqService.discard(id, reason).pipe(
          map(() => DeadLettersActions.discardRecordSuccess({ id })),
          catchError(err => of(DeadLettersActions.discardRecordFailure({ error: err.message || 'Discard action failed' })))
        )
      )
    )
  );
}
