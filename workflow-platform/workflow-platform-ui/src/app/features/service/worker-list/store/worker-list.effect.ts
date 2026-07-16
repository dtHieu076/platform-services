import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { WorkerListActions } from './worker-list.action';
import { WorkerFacade } from '../../data-access/worker.facade';

@Injectable()
export class WorkerListEffects {
    private readonly actions$ = inject(Actions);
    private readonly workerFacade = inject(WorkerFacade);

    loadWorkers$ = createEffect(() =>
        this.actions$.pipe(
            ofType(WorkerListActions.loadWorkers),
            switchMap(({ filter }) =>
                this.workerFacade.list({
                    serviceId: filter.serviceId,
                    topic: filter.topic,
                    environment: filter.environment
                }).pipe(
                    map(response =>
                        WorkerListActions.loadWorkersSuccess({
                            workers: response.data || []
                        })
                    ),
                    catchError(error =>
                        of(WorkerListActions.loadWorkersFailure({ error }))
                    )
                )
            )
        )
    );
}