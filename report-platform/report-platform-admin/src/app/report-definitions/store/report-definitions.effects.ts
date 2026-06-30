import { Injectable, inject } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { ReportDefinitionsService } from '../services/report-definitions.service';
import { ReportDefinitionActions } from './report-definitions.actions';
import { catchError, map, mergeMap, of } from 'rxjs';

@Injectable()
export class ReportDefinitionsEffects {
  private actions$ = inject(Actions);
  private defsService = inject(ReportDefinitionsService);

  loadDefinitions$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ReportDefinitionActions.loadDefinitions),
      mergeMap(() =>
        this.defsService.getDefinitions().pipe(
          map(definitions => ReportDefinitionActions.loadDefinitionsSuccess({ definitions })),
          catchError(err => of(ReportDefinitionActions.loadDefinitionsFailure({ error: err.message || 'Failed to load report definitions' })))
        )
      )
    )
  );

  createDefinition$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ReportDefinitionActions.createDefinition),
      mergeMap(action =>
        this.defsService.create(
          action.tenantId,
          action.reportCode,
          action.templateId,
          action.schema,
          action.complexity,
          action.defaultFormat,
          (action as any).subReportCount || 0,
          (action as any).resultTtlSeconds || 86400,
          (action as any).deliveryPreference,
          (action as any).deliveryPipeline
        ).pipe(
          map(definition => ReportDefinitionActions.createDefinitionSuccess({ definition })),
          catchError(err => of(ReportDefinitionActions.createDefinitionFailure({ error: err.message || 'Failed to create report definition' })))
        )
      )
    )
  );

  publishVersion$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ReportDefinitionActions.publishVersion),
      mergeMap(({ id, versionId }) =>
        this.defsService.publishVersion(id, versionId).pipe(
          map(() => ReportDefinitionActions.loadDefinitions()),
          catchError(err => of(ReportDefinitionActions.publishVersionFailure({ error: err.message || 'Publish version failed' })))
        )
      )
    )
  );
}
