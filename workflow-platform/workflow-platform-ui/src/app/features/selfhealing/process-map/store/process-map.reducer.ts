import { createFeatureSelector, createReducer, on } from '@ngrx/store';

import { ProcessMapActions } from './process-map.action';
import { ProcessMapState, initialProcessMapState } from '../types/process-map.state';
import type { ElementHeat } from '../process-map.service';

export const processMapReducer = createReducer(
  initialProcessMapState,

  // Definitions
  on(ProcessMapActions.loadDefinitions, (state): ProcessMapState => ({
    ...state,
    definitionsStatus: 'loading',
    definitionsError: null,
  })),
  on(ProcessMapActions.loadDefinitionsSuccess, (state, { items }): ProcessMapState => ({
    ...state,
    definitionsStatus: 'succeeded',
    definitions: items,
    selectedProcessDefinitionId: state.selectedProcessDefinitionId ?? items[0]?.id ?? null,
  })),
  on(ProcessMapActions.loadDefinitionsFailure, (state, { error }): ProcessMapState => ({
    ...state,
    definitionsStatus: 'failed',
    definitionsError: error,
  })),

  // Filter changes
  on(ProcessMapActions.selectProcessDefinition, (state, { id }): ProcessMapState => ({
    ...state,
    selectedProcessDefinitionId: id,
    bpmnXml: null,
    bpmnStatus: 'idle',
    heatmap: new Map(),
    heatmapStatus: 'idle',
    selectedElementId: null,
    elementFailures: [],
  })),
  on(ProcessMapActions.changeTimeRange, (state, { from, to }): ProcessMapState => ({
    ...state,
    from,
    to,
  })),
  on(ProcessMapActions.changeSeverityFilter, (state, { severity }): ProcessMapState => ({
    ...state,
    severityFilter: severity,
  })),

  // BPMN
  on(ProcessMapActions.loadBpmn, (state): ProcessMapState => ({
    ...state,
    bpmnStatus: 'loading',
    bpmnError: null,
  })),
  on(ProcessMapActions.loadBpmnSuccess, (state, { xml }): ProcessMapState => ({
    ...state,
    bpmnStatus: 'succeeded',
    bpmnXml: xml,
  })),
  on(ProcessMapActions.loadBpmnFailure, (state, { error }): ProcessMapState => ({
    ...state,
    bpmnStatus: 'failed',
    bpmnError: error,
  })),

  // Heatmap
  on(ProcessMapActions.loadHeatmap, (state): ProcessMapState => ({
    ...state,
    heatmapStatus: 'loading',
    heatmapError: null,
  })),
  on(ProcessMapActions.loadHeatmapSuccess, (state, { heatmap }): ProcessMapState => {
    const map = new Map<string, ElementHeat>();
    for (const h of heatmap) map.set(h.elementId, h);
    return { ...state, heatmapStatus: 'succeeded', heatmap: map };
  }),
  on(ProcessMapActions.loadHeatmapFailure, (state, { error }): ProcessMapState => ({
    ...state,
    heatmapStatus: 'failed',
    heatmapError: error,
  })),

  // Selected element
  on(ProcessMapActions.selectElement, (state, { elementId }): ProcessMapState => ({
    ...state,
    selectedElementId: elementId,
    elementFailures: [],
    elementFailuresStatus: 'idle',
    elementFailuresError: null,
  })),
  on(ProcessMapActions.clearSelectedElement, (state): ProcessMapState => ({
    ...state,
    selectedElementId: null,
    elementFailures: [],
  })),
  on(ProcessMapActions.loadElementFailures, (state): ProcessMapState => ({
    ...state,
    elementFailuresStatus: 'loading',
    elementFailuresError: null,
  })),
  on(ProcessMapActions.loadElementFailuresSuccess, (state, { items }): ProcessMapState => ({
    ...state,
    elementFailuresStatus: 'succeeded',
    elementFailures: items,
  })),
  on(ProcessMapActions.loadElementFailuresFailure, (state, { error }): ProcessMapState => ({
    ...state,
    elementFailuresStatus: 'failed',
    elementFailuresError: error,
  })),

  on(ProcessMapActions.reset, (): ProcessMapState => ({ ...initialProcessMapState })),
);

export const selectProcessMapState = createFeatureSelector<ProcessMapState>('processMap');
