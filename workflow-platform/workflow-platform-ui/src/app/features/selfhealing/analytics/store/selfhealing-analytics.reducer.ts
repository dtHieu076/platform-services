import { createFeatureSelector, createReducer, on } from '@ngrx/store';

import { SelfhealingAnalyticsActions } from './selfhealing-analytics.action';
import {
  SelfhealingAnalyticsState,
  initialSelfhealingAnalyticsState,
  AnalyticsPreset,
} from '../types/selfhealing-analytics.state';

function presetToRange(preset: AnalyticsPreset): { from: string; to: string } {
  const to = new Date();
  const days = preset === '7d' ? 7 : preset === '30d' ? 30 : 90;
  const from = new Date(to.getTime() - days * 24 * 3600 * 1000);
  return { from: from.toISOString(), to: to.toISOString() };
}

export const selfhealingAnalyticsReducer = createReducer(
  initialSelfhealingAnalyticsState,

  on(SelfhealingAnalyticsActions.setPreset, (state, { preset }): SelfhealingAnalyticsState => {
    if (preset === 'custom') return { ...state, preset };
    return { ...state, preset, range: presetToRange(preset) };
  }),
  on(SelfhealingAnalyticsActions.setRange, (state, { range }): SelfhealingAnalyticsState => ({
    ...state,
    preset: 'custom',
    range,
  })),
  on(SelfhealingAnalyticsActions.setGranularity, (state, { granularity }): SelfhealingAnalyticsState => ({
    ...state,
    granularity,
  })),
  on(SelfhealingAnalyticsActions.loadRoi, (state): SelfhealingAnalyticsState => ({
    ...state,
    roiStatus: 'loading',
    roiError: null,
  })),
  on(SelfhealingAnalyticsActions.loadRoiSuccess, (state, { roi }): SelfhealingAnalyticsState => ({
    ...state,
    roiStatus: 'succeeded',
    roi,
    roiError: null,
  })),
  on(SelfhealingAnalyticsActions.loadRoiFailure, (state, { error }): SelfhealingAnalyticsState => ({
    ...state,
    roiStatus: 'failed',
    roiError: error,
  })),
  on(SelfhealingAnalyticsActions.loadOverviewSuccess, (state, { overview }): SelfhealingAnalyticsState => ({
    ...state,
    overviewStatus: 'succeeded',
    overview,
    overviewError: null,
  })),
  on(SelfhealingAnalyticsActions.loadOverviewFailure, (state, { error }): SelfhealingAnalyticsState => ({
    ...state,
    overviewStatus: 'failed',
    overviewError: error,
  })),

  on(SelfhealingAnalyticsActions.loadMttrSuccess, (state, { points }): SelfhealingAnalyticsState => ({
    ...state,
    mttrStatus: 'succeeded',
    mttrPoints: points,
    mttrError: null,
  })),
  on(SelfhealingAnalyticsActions.loadMttrFailure, (state, { error }): SelfhealingAnalyticsState => ({
    ...state,
    mttrStatus: 'failed',
    mttrError: error,
  })),

  on(SelfhealingAnalyticsActions.loadAutoFixSuccess, (state, { points }): SelfhealingAnalyticsState => ({
    ...state,
    autoFixStatus: 'succeeded',
    autoFixPoints: points,
    autoFixError: null,
  })),
  on(SelfhealingAnalyticsActions.loadAutoFixFailure, (state, { error }): SelfhealingAnalyticsState => ({
    ...state,
    autoFixStatus: 'failed',
    autoFixError: error,
  })),

  on(SelfhealingAnalyticsActions.loadLlmUsageSuccess, (state, { points }): SelfhealingAnalyticsState => ({
    ...state,
    llmUsageStatus: 'succeeded',
    llmUsagePoints: points,
    llmUsageError: null,
  })),
  on(SelfhealingAnalyticsActions.loadLlmUsageFailure, (state, { error }): SelfhealingAnalyticsState => ({
    ...state,
    llmUsageStatus: 'failed',
    llmUsageError: error,
  })),

  on(SelfhealingAnalyticsActions.loadWrongActionsSuccess, (state, { items }): SelfhealingAnalyticsState => ({
    ...state,
    wrongActionsStatus: 'succeeded',
    wrongActions: items,
    wrongActionsError: null,
  })),
  on(SelfhealingAnalyticsActions.loadWrongActionsFailure, (state, { error }): SelfhealingAnalyticsState => ({
    ...state,
    wrongActionsStatus: 'failed',
    wrongActionsError: error,
  })),

  on(SelfhealingAnalyticsActions.loadSilentErrorsSuccess, (state, { points }): SelfhealingAnalyticsState => ({
    ...state,
    silentErrorsStatus: 'succeeded',
    silentErrorsPoints: points,
    silentErrorsError: null,
  })),
  on(SelfhealingAnalyticsActions.loadSilentErrorsFailure, (state, { error }): SelfhealingAnalyticsState => ({
    ...state,
    silentErrorsStatus: 'failed',
    silentErrorsError: error,
  })),

  on(SelfhealingAnalyticsActions.loadEvaluation, (state): SelfhealingAnalyticsState => ({
    ...state,
    evaluationStatus: 'loading',
    evaluationError: null,
  })),
  on(SelfhealingAnalyticsActions.loadEvaluationSuccess, (state, { report }): SelfhealingAnalyticsState => ({
    ...state,
    evaluationStatus: 'succeeded',
    evaluation: report,
    evaluationError: null,
  })),
  on(SelfhealingAnalyticsActions.loadEvaluationFailure, (state, { error }): SelfhealingAnalyticsState => ({
    ...state,
    evaluationStatus: 'failed',
    evaluationError: error,
  })),

  on(SelfhealingAnalyticsActions.reset, (): SelfhealingAnalyticsState => ({
    ...initialSelfhealingAnalyticsState,
    range: presetToRange('7d'),
  })),
);

export const selectSelfhealingAnalyticsState = createFeatureSelector<SelfhealingAnalyticsState>('selfhealingAnalytics');
