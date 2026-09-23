import { normalizeApiError } from '../../../../core/http/http-error.util';
import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { WorkerListActions } from './worker-list.action';
import { WorkerService } from '../../services/worker.service';

@Injectable()
export class WorkerListEffects {
    private readonly actions$ = inject(Actions);
    private readonly workerService = inject(WorkerService);

    loadWorkers$ = createEffect(() =>
        this.actions$.pipe(
            ofType(WorkerListActions.loadWorkers),
            switchMap(({ filter }) =>
                this.workerService.list({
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
                        of(WorkerListActions.loadWorkersFailure({ error:normalizeApiError(error)}))
                    )
                )
            )
        )
    );
}
