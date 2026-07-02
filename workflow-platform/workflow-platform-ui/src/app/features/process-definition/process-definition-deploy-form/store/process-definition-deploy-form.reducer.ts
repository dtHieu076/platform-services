import { createReducer, on } from '@ngrx/store';
import {
  ProcessDefinitionDeployFormState,
  initialProcessDefinitionDeployFormState,
} from '../types/process-definition-deploy-form.state';
import { ProcessDefinitionDeployFormActions } from './process-definition-deploy-form.action';

export const processDefinitionDeployFormReducer = createReducer(
  initialProcessDefinitionDeployFormState,
  on(ProcessDefinitionDeployFormActions.deploy, (state) => ({
    ...state,
    status: 'loading',
    deployError: null,
  })),
  on(ProcessDefinitionDeployFormActions.deploySuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    deployResult: response,
  })),
  on(ProcessDefinitionDeployFormActions.deployFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    deployError: error,
  })),
  on(ProcessDefinitionDeployFormActions.validate, (state) => ({
    ...state,
    validateStatus: 'loading',
    validateError: null,
  })),
  on(ProcessDefinitionDeployFormActions.validateSuccess, (state, { response }) => ({
    ...state,
    validateStatus: 'succeeded',
    validateResult: response,
  })),
  on(ProcessDefinitionDeployFormActions.validateFailure, (state, { error }) => ({
    ...state,
    validateStatus: 'failed',
    validateError: error,
  })),
  on(ProcessDefinitionDeployFormActions.reset, () => ({
    ...initialProcessDefinitionDeployFormState,
  })),
);
