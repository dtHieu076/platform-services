import { createFeature, createReducer, on } from '@ngrx/store';
import { ReportDefinitionActions } from './report-definitions.actions';
import { initialReportDefinitionState } from '../types/report-definitions.state';

export const reportDefinitionsFeature = createFeature({
  name: 'reportDefinitions',
  reducer: createReducer(
    initialReportDefinitionState,
    on(ReportDefinitionActions.loadDefinitions, (state) => ({ ...state, status: 'loading' as const })),
    on(ReportDefinitionActions.loadDefinitionsSuccess, (state, { definitions }) => ({ ...state, status: 'success' as const, definitions })),
    on(ReportDefinitionActions.loadDefinitionsFailure, (state, { error }) => ({ ...state, status: 'error' as const, error })),
    on(ReportDefinitionActions.createDefinitionSuccess, (state, { definition }) => ({
      ...state,
      definitions: [definition, ...state.definitions]
    }))
  )
});
