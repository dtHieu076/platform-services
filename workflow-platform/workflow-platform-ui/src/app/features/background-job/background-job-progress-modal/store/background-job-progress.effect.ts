import { normalizeApiError } from '../../../../core/http/http-error.util';
import { inject, Injectable } from '@angular/core'; import { Actions, createEffect, ofType } from '@ngrx/effects'; import { of, timer } from 'rxjs'; import { catchError, concatMap, map, takeUntil } from 'rxjs/operators'; import { BackgroundJobProgressActions } from './background-job-progress.action'; import { BackgroundJobService } from '../../services/background-job.service';
import { EnvContextService } from '../../../../core/context/env-context.service';

@Injectable()
export class BackgroundJobProgressEffects {
    private readonly actions$ = inject(Actions);
    private readonly api = inject(BackgroundJobService);
    private readonly env = inject(EnvContextService);

    // ✅ Dùng concatMap thay vì switchMap để tránh cancel request khi API chậm > 3s
    pollingLoop$ = createEffect(() =>
        this.actions$.pipe(
            ofType(BackgroundJobProgressActions.startPolling),
            concatMap(({ jobId }) =>
                timer(0, 3000).pipe(
                    concatMap(() =>
                        this.api.getById(jobId).pipe(
                            map(r => BackgroundJobProgressActions.pollTickSuccess({ response: r.data! })),
                            catchError(error => of(BackgroundJobProgressActions.pollTickFailure({ error:normalizeApiError(error)})))
                        )
                    ),
                    takeUntil(this.actions$.pipe(ofType(
                        BackgroundJobProgressActions.stopPolling,
                        BackgroundJobProgressActions.reset
                    )))
                )
            )
        )
    );

    // Auto-stop polling khi job đạt trạng thái terminal
    autoStopOnTerminal$ = createEffect(() =>
        this.actions$.pipe(
            ofType(BackgroundJobProgressActions.pollTickSuccess),
            map(({ response }) => {
                const terminal = ['completed', 'failed', 'cancelled'];
                return terminal.includes(response.status || '')
                    ? BackgroundJobProgressActions.stopPolling()
                    : { type: 'NOOP' } as any;
            })
        )
    );

    cancel$ = createEffect(() =>
        this.actions$.pipe(
            ofType(BackgroundJobProgressActions.cancelJob),
            concatMap(({ jobId }) =>
                this.api.cancel(jobId).pipe(
                    map(() => BackgroundJobProgressActions.cancelJobSuccess()),
                    catchError(error => of(BackgroundJobProgressActions.cancelJobFailure({ error:normalizeApiError(error)})))
                )
            )
        )
    );
}
