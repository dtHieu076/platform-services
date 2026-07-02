import { createReducer, on } from '@ngrx/store';
import { EnvironmentState, initialEnvironmentState } from '../types/environment.state';
import { EnvironmentActions } from './environment.action';

export const environmentReducer = createReducer(
  initialEnvironmentState,
  on(EnvironmentActions.loadList, (state) => ({
    ...state,
    status: 'loading',
    error: null,
  })),
  on(EnvironmentActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    environments: response,
  })),
  on(EnvironmentActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(EnvironmentActions.createEnvironment, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(EnvironmentActions.createEnvironmentSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    environments: [response, ...(state.environments || [])],
  })),
  on(EnvironmentActions.createEnvironmentFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  on(EnvironmentActions.reset, () => ({
    ...initialEnvironmentState,
  })),
);
