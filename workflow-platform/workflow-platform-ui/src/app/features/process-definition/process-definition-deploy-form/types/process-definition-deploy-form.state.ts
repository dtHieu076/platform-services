import {
  ProcessDefinitionResponse,
  ProcessDefinitionDetailResponse,
  ValidateBpmnResponse,
  MigratePreflightResponse,
} from '../../../../core/api';
import { VersionMigrationPolicy } from '../store/process-definition-deploy-form.action';

export interface ProcessDefinitionDeployFormState {
  file: File | null;

  deployStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  deployResult: ProcessDefinitionResponse | null;
  deployError: any | null;

  validateStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  validateResult: ValidateBpmnResponse | null;
  validateError: any | null;

  preflightStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  preflightResult: MigratePreflightResponse | null;
  preflightError: any | null;

  parentProcess: ProcessDefinitionDetailResponse | null;
  parentProcessStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  parentProcessError: any | null;

  migrationPolicy: VersionMigrationPolicy;
}

export const initialProcessDefinitionDeployFormState: ProcessDefinitionDeployFormState = {
  file: null,
  deployStatus: 'idle',
  deployResult: null,
  deployError: null,
  validateStatus: 'idle',
  validateResult: null,
  validateError: null,
  preflightStatus: 'idle',
  preflightResult: null,
  preflightError: null,
  parentProcess: null,
  parentProcessStatus: 'idle',
  parentProcessError: null,
  migrationPolicy: 'keep_old',
};