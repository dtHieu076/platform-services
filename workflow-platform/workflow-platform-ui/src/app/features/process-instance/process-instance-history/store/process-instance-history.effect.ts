import { normalizeApiError } from '../../../../core/http/http-error.util';
﻿import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { ProcessInstanceHistoryActions } from './process-instance-history.action';
import { ProcessInstanceService } from '../../services/process-instance.service';
import { EnvContextService } from '../../../../core/context/env-context.service';

@Injectable()
export class ProcessInstanceHistoryEffects {
  private actions$ = inject(Actions);
  private processInstanceService = inject(ProcessInstanceService);
  private env = inject(EnvContextService);

  // US-016: Load lịch sử thực thi đầy đủ
  loadHistory$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceHistoryActions.loadHistory),
      switchMap(({ id }) =>
        this.processInstanceService.processInstanceGetHistory(this.env.current(), id).pipe(
          map((response) => ProcessInstanceHistoryActions.loadHistorySuccess({ response: response.data! })),
          catchError((error) => of(ProcessInstanceHistoryActions.loadHistoryFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );
}
