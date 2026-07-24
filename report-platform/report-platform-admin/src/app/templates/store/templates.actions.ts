import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ReportTemplate, OutputFormat } from '../../shared/types/template.model';

export const TemplateActions = createActionGroup({
  source: 'Templates',
  events: {
    'Load Templates': emptyProps(),
    'Load Templates Success': props<{ templates: ReportTemplate[] }>(),
    'Load Templates Failure': props<{ error: string }>(),
    'Upload Template': props<{ tenantId: string; file: File; formats: OutputFormat[] }>(),
    'Upload Template Success': props<{ template: ReportTemplate }>(),
    'Upload Template Failure': props<{ error: string }>(),
    'Test Render': props<{ id: string; sampleData: any; outputFormat: string }>(),
    'Test Render Success': props<{ previewUrl: string; expiresAt: string }>(),
    'Test Render Failure': props<{ error: string }>(),

    'Delete Template': props<{ id: string }>(),
    'Delete Template Success': props<{ id: string }>(),
    'Delete Template Failure': props<{ error: string }>()
  }
});
