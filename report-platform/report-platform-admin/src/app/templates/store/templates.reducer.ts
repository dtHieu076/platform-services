import { createFeature, createReducer, on } from '@ngrx/store';
import { TemplateActions } from './templates.actions';
import { initialTemplateState } from '../types/template.state';

export const templatesFeature = createFeature({
  name: 'templates',
  reducer: createReducer(
    initialTemplateState,
    on(TemplateActions.loadTemplates, (state) => ({ ...state, status: 'loading' as const })),
    on(TemplateActions.loadTemplatesSuccess, (state, { templates }) => ({ ...state, status: 'success' as const, templates })),
    on(TemplateActions.loadTemplatesFailure, (state, { error }) => ({ ...state, status: 'error' as const, error })),
    on(TemplateActions.uploadTemplateSuccess, (state, { template }) => ({
      ...state,
      templates: [template, ...state.templates]
    })),
    on(TemplateActions.deleteTemplateSuccess, (state, { id }) => ({
      ...state,
      templates: state.templates.filter(t => t.id !== id)
    }))
  )
});
