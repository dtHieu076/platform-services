import { Injectable, inject } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { JobsService } from '../services/jobs.service';
import { JobsActions } from './jobs.actions';
import { catchError, map, mergeMap, of } from 'rxjs';

@Injectable()
export class JobsEffects {
  private actions$ = inject(Actions);
  private jobsService = inject(JobsService);

  loadJobs$ = createEffect(() =>
    this.actions$.pipe(
      ofType(JobsActions.loadJobs),
      mergeMap(() =>
        this.jobsService.getJobs().pipe(
          map(jobs => JobsActions.loadJobsSuccess({ jobs })),
          catchError(err => of(JobsActions.loadJobsFailure({ error: err.message || 'Failed to fetch job records' })))
        )
      )
    )
  );

  cancelJob$ = createEffect(() =>
    this.actions$.pipe(
      ofType(JobsActions.forceCancelJob),
      mergeMap(({ jobId, reason }) =>
        this.jobsService.forceCancel(jobId, reason).pipe(
          map(() => JobsActions.forceCancelJobSuccess({ jobId })),
          catchError(err => of(JobsActions.forceCancelJobFailure({ error: err.message || 'Force cancellation failed' })))
        )
      )
    )
  );
}
