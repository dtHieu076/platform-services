import { Injectable, inject } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { TemplatesService } from '../services/templates.service';
import { TemplateActions } from './templates.actions';
import { catchError, map, mergeMap, of } from 'rxjs';

@Injectable()
export class TemplatesEffects {
  private actions$ = inject(Actions);
  private templatesService = inject(TemplatesService);

  loadTemplates$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TemplateActions.loadTemplates),
      mergeMap(() =>
        this.templatesService.getTemplates().pipe(
          // SỬA BUG NG02200: Trích xuất mảng 'items' từ đối tượng PageResponse phân trang mới để cấp cho Reducer
          map(data => TemplateActions.loadTemplatesSuccess({ templates: data.items || [] })),
          catchError(err => of(TemplateActions.loadTemplatesFailure({ error: err.message || 'Failed to load templates' })))
        )
      )
    )
  );

  uploadTemplate$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TemplateActions.uploadTemplate),
      mergeMap(({ tenantId, file, formats }) =>
        this.templatesService.upload(tenantId, file, formats).pipe(
          map(template => TemplateActions.uploadTemplateSuccess({ template })),
          catchError(err => of(TemplateActions.uploadTemplateFailure({ error: err.message || 'Failed to upload template' })))
        )
      )
    )
  );

  testRender$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TemplateActions.testRender),
      mergeMap(({ id, sampleData, outputFormat }) =>
        this.templatesService.testRender(id, sampleData, outputFormat).pipe(
          map(res => TemplateActions.testRenderSuccess({ previewUrl: res.previewUrl, expiresAt: res.expiresAt })),
          catchError(err => of(TemplateActions.testRenderFailure({ error: err.message || 'Test render engine error' })))
        )
      )
    )
  );

  deleteTemplate$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TemplateActions.deleteTemplate),
      mergeMap(({ id }) =>
        this.templatesService.deleteTemplate(id).pipe(
          map(() => TemplateActions.deleteTemplateSuccess({ id })),
          catchError(err => of(TemplateActions.deleteTemplateFailure({ error: err.message || 'Failed to delete template' })))
        )
      )
    )
  );
}