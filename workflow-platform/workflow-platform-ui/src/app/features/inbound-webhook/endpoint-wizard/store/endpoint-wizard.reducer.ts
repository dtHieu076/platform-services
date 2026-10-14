import { createFeatureSelector, createReducer, on } from '@ngrx/store';

import {
  EndpointWizardState,
  PayloadMappingRow,
  WizardDraft,
  WizardStep,
  initialEndpointWizardState,
} from '../types/endpoint-wizard.state';
import { EndpointWizardActions } from './endpoint-wizard.action';

const STEP_ORDER: readonly WizardStep[] = ['provider', 'config', 'confirmation'];

export const endpointWizardReducer = createReducer(
  initialEndpointWizardState,

  // ============================================================
  // Navigation
  // ============================================================
  on(EndpointWizardActions.goToStep, (state, { step }): EndpointWizardState => ({
    ...state,
    step,
    visitedSteps: markVisited(state.visitedSteps, step),
  })),

  on(EndpointWizardActions.nextStep, (state): EndpointWizardState => {
    const next = nextOf(state.step);
    if (next === null) return state;
    return {
      ...state,
      step: next,
      visitedSteps: markVisited(state.visitedSteps, next),
    };
  }),

  on(EndpointWizardActions.previousStep, (state): EndpointWizardState => {
    const prev = prevOf(state.step);
    if (prev === null) return state;
    return { ...state, step: prev };
  }),

  // ============================================================
  // Draft mutations
  // ============================================================
  on(EndpointWizardActions.patchDraft, (state, { patch }): EndpointWizardState => ({
    ...state,
    draft: { ...state.draft, ...patch },
  })),

  // ============================================================
  // Mapping rows
  // ============================================================
  on(EndpointWizardActions.addMappingRow, (state): EndpointWizardState => ({
    ...state,
    draft: {
      ...state.draft,
      payloadMapping: [...state.draft.payloadMapping, newRow()],
    },
  })),

  on(EndpointWizardActions.removeMappingRow, (state, { id }): EndpointWizardState => ({
    ...state,
    draft: {
      ...state.draft,
      payloadMapping: state.draft.payloadMapping.filter((r) => r.id !== id),
    },
  })),

  on(EndpointWizardActions.updateMappingRow, (state, { id, variable, path }): EndpointWizardState => ({
    ...state,
    draft: {
      ...state.draft,
      payloadMapping: state.draft.payloadMapping.map((row) =>
        row.id === id
          ? {
              ...row,
              variable: variable !== undefined ? variable : row.variable,
              path: path !== undefined ? path : row.path,
            }
          : row,
      ),
    },
  })),

  // ============================================================
  // Submit
  // ============================================================
  on(EndpointWizardActions.submit, (state): EndpointWizardState => ({
    ...state,
    submitStatus: 'loading',
    submitError: null,
  })),

  on(EndpointWizardActions.submitSuccess, (state, { response }): EndpointWizardState => ({
    ...state,
    submitStatus: 'succeeded',
    createdEndpoint: response,
    submitError: null,
  })),

  on(EndpointWizardActions.submitFailure, (state, { error }): EndpointWizardState => ({
    ...state,
    submitStatus: 'failed',
    submitError: error,
  })),

  on(EndpointWizardActions.clearSubmitError, (state): EndpointWizardState => ({ ...state, submitError: null })),

  on(EndpointWizardActions.reset, (): EndpointWizardState => ({ ...initialEndpointWizardState })),
);

// ============================================================
// Helpers
// ============================================================

function markVisited(visited: readonly WizardStep[], step: WizardStep): readonly WizardStep[] {
  return visited.includes(step) ? visited : [...visited, step];
}

function nextOf(step: WizardStep): WizardStep | null {
  const idx = STEP_ORDER.indexOf(step);
  return idx === -1 || idx === STEP_ORDER.length - 1 ? null : STEP_ORDER[idx + 1];
}

function prevOf(step: WizardStep): WizardStep | null {
  const idx = STEP_ORDER.indexOf(step);
  return idx <= 0 ? null : STEP_ORDER[idx - 1];
}

function newRow(): PayloadMappingRow {
  return {
    id: `row-${Math.random().toString(36).slice(2, 10)}`,
    variable: '',
    path: '',
  };
}

export const selectEndpointWizardState = createFeatureSelector<EndpointWizardState>('endpointWizard');
