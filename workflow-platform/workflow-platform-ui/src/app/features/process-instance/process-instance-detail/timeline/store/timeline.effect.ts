import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap, withLatestFrom } from 'rxjs/operators';
import { Store } from '@ngrx/store';

import { ProcessInstanceService } from '../../../services/process-instance.service';
import { EnvContextService } from '../../../../../core/context/env-context.service';
import { normalizeApiError } from '../../../../../core/http/http-error.util';
import { TimelineActions } from './timeline.action';
import { TimelineState } from '../types/timeline.state';

@Injectable()
export class TimelineEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(ProcessInstanceService);
  private readonly env = inject(EnvContextService);
  private readonly store = inject(Store<{ processInstanceTimeline: TimelineState }>);

  readonly loadTimeline$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TimelineActions.loadTimeline),
      switchMap(({ instanceId, from, to, eventTypes, pageSize }) =>
        this.api
          .processInstanceGetTimeline(this.env.current(), instanceId, {
            from,
            to,
            eventTypes,
            page: 1,
            pageSize: pageSize ?? 50,
          })
          .pipe(
            map((response) => {
              const data = response?.data;
              if (!data) {
                return TimelineActions.loadTimelineFailure({
                  error: normalizeApiError(new Error('Empty timeline response')),
                });
              }
              return TimelineActions.loadTimelineSuccess({ response: data });
            }),
            catchError((error) => of(TimelineActions.loadTimelineFailure({ error: normalizeApiError(error) }))),
          ),
      ),
    ),
  );

  readonly loadMore$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TimelineActions.loadMore),
      withLatestFrom(this.store.select((s) => s.processInstanceTimeline)),
      switchMap(([_, state]) => {
        const nextPage = (state?.page ?? 1) + 1;
        const instanceId = state?.instanceId;
        if (!instanceId) return of();

        return this.api
          .processInstanceGetTimeline(this.env.current(), instanceId, {
            page: nextPage,
            pageSize: state.pageSize,
          })
          .pipe(
            map((response) => {
              const data = response?.data;
              if (!data) {
                return TimelineActions.loadMoreFailure({
                  error: normalizeApiError(new Error('Empty timeline response')),
                });
              }
              return TimelineActions.loadMoreSuccess({ response: data });
            }),
            catchError((error) => of(TimelineActions.loadMoreFailure({ error: normalizeApiError(error) }))),
          );
      }),
    ),
  );
}
