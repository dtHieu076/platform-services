import { createFeatureSelector } from '@ngrx/store';
﻿import { createReducer, on } from '@ngrx/store';
import { ProcessDefinitionDeployFormState, initialProcessDefinitionDeployFormState } from '../types/process-definition-deploy-form.state';
import { ProcessDefinitionDeployFormActions } from './process-definition-deploy-form.action';

export const processDefinitionDeployFormReducer = createReducer(
  initialProcessDefinitionDeployFormState,

  on(ProcessDefinitionDeployFormActions.setFile, (state, { file }) => ({
    ...state,
    file,
    validateStatus: 'idle' as const,
    validateResult: null,
    validateError: null,
    preflightResult: null,
    preflightStatus: 'idle' as const,
  })),

  on(ProcessDefinitionDeployFormActions.clearFile, (state) => ({
    ...state,
    file: null,
    validateStatus: 'idle' as const,
    validateResult: null,
    validateError: null,
    preflightResult: null,
    preflightStatus: 'idle' as const,
  })),

  on(ProcessDefinitionDeployFormActions.validate, (state) => ({
    ...state,
    validateStatus: 'loading' as const,
    validateError: null,
  })),

  on(ProcessDefinitionDeployFormActions.validateSuccess, (state, { response }) => ({
    ...state,
    validateStatus: 'succeeded' as const,
    validateResult: response,
  })),

  on(ProcessDefinitionDeployFormActions.validateFailure, (state, { error }) => ({
    ...state,
    validateStatus: 'failed' as const,
    validateError: error,
  })),

  on(ProcessDefinitionDeployFormActions.resetValidate, (state) => ({
    ...state,
    validateStatus: 'idle' as const,
    validateResult: null,
    validateError: null,
  })),

  on(ProcessDefinitionDeployFormActions.deploy, (state) => ({
    ...state,
    deployStatus: 'loading' as const,
    deployError: null,
  })),

  on(ProcessDefinitionDeployFormActions.deploySuccess, (state, { response }) => ({
    ...state,
    deployStatus: 'succeeded' as const,
    deployResult: response,
  })),

  on(ProcessDefinitionDeployFormActions.deployFailure, (state, { error }) => ({
    ...state,
    deployStatus: 'failed' as const,
    deployError: error,
  })),

  on(ProcessDefinitionDeployFormActions.deployNewVersion, (state) => ({
    ...state,
    deployStatus: 'loading' as const,
    deployError: null,
  })),

  on(ProcessDefinitionDeployFormActions.deployNewVersionSuccess, (state, { response }) => ({
    ...state,
    deployStatus: 'succeeded' as const,
    deployResult: response,
  })),

  on(ProcessDefinitionDeployFormActions.deployNewVersionFailure, (state, { error }) => ({
    ...state,
    deployStatus: 'failed' as const,
    deployError: error,
  })),

  on(ProcessDefinitionDeployFormActions.loadPreflightCheck, (state) => ({
    ...state,
    preflightStatus: 'loading' as const,
    preflightError: null,
  })),

  on(ProcessDefinitionDeployFormActions.loadPreflightCheckSuccess, (state, { response }) => ({
    ...state,
    preflightStatus: 'succeeded' as const,
    preflightResult: response,
  })),

  on(ProcessDefinitionDeployFormActions.loadPreflightCheckFailure, (state, { error }) => ({
    ...state,
    preflightStatus: 'failed' as const,
    preflightError: error,
  })),

  on(ProcessDefinitionDeployFormActions.resetPreflightCheck, (state) => ({
    ...state,
    preflightStatus: 'idle' as const,
    preflightResult: null,
    preflightError: null,
  })),

  on(ProcessDefinitionDeployFormActions.loadParentProcess, (state) => ({
    ...state,
    parentProcessStatus: 'loading' as const,
    parentProcessError: null,
  })),

  on(ProcessDefinitionDeployFormActions.loadParentProcessSuccess, (state, { response }) => ({
    ...state,
    parentProcessStatus: 'succeeded' as const,
    parentProcess: response,
  })),

  on(ProcessDefinitionDeployFormActions.loadParentProcessFailure, (state, { error }) => ({
    ...state,
    parentProcessStatus: 'failed' as const,
    parentProcessError: error,
  })),

  on(ProcessDefinitionDeployFormActions.setMigrationPolicy, (state, { policy }) => ({
    ...state,
    migrationPolicy: policy,
  })),

  on(ProcessDefinitionDeployFormActions.reset, () => ({
    ...initialProcessDefinitionDeployFormState,
  })),
);

export const selectProcessDefinitionDeployFormState = createFeatureSelector<ProcessDefinitionDeployFormState>('processDefinitionDeployForm');
