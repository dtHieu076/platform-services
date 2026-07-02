import { ProcessDefinitionResponse } from '../../../../core/api';
import { ValidateBpmnResponse } from '../../../../core/api';

export interface ProcessDefinitionDeployFormState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  deployResult: ProcessDefinitionResponse | null;
  deployError: any | null;
  validateStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  validateResult: ValidateBpmnResponse | null;
  validateError: any | null;
}

export const initialProcessDefinitionDeployFormState: ProcessDefinitionDeployFormState = {
  status: 'idle',
  deployResult: null,
  deployError: null,
  validateStatus: 'idle',
  validateResult: null,
  validateError: null,
};
