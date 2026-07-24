import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ReportDefinition, SchemaField } from '../../shared/types/report-definition.model';

export const ReportDefinitionActions = createActionGroup({
  source: 'Report Definitions',
  events: {
    'Load Definitions': emptyProps(),
    'Load Definitions Success': props<{ definitions: ReportDefinition[] }>(),
    'Load Definitions Failure': props<{ error: string }>(),

    'Create Definition': props<{
      tenantId: string;
      reportCode: string;
      templateId: string;
      schema: SchemaField[];
      complexity: 'LOW' | 'MEDIUM' | 'HIGH';
      defaultFormat: string;
      subReportCount?: number;
      resultTtlSeconds?: number;
      deliveryPreference?: any;
      deliveryPipeline?: any;
    }>(),
    'Create Definition Success': props<{ definition: ReportDefinition }>(),
    'Create Definition Failure': props<{ error: string }>(),

    'Publish Version': props<{ id: string; versionId: string }>(),
    'Publish Version Success': props<{ definition: ReportDefinition }>(),
    'Publish Version Failure': props<{ error: string }>()
  }
});
