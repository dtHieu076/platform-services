import { Injectable, inject } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { AuditLogsService } from '../services/audit-logs.service';
import { AuditLogsActions } from './audit-logs.actions';
import { catchError, map, mergeMap, of } from 'rxjs';

@Injectable()
export class AuditLogsEffects {
  private actions$ = inject(Actions);
  private auditService = inject(AuditLogsService);

  loadLogs$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuditLogsActions.loadLogs),
      mergeMap(({ filters }) => 
        this.auditService.getLogs(filters).pipe( 
          map(logs => AuditLogsActions.loadLogsSuccess({ logs })),
          catchError(err => of(AuditLogsActions.loadLogsFailure({ error: err.message || 'Failed to query audit trail logs' })))
        )
      )
    )
  );
}