import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { ProcessDefinitionResponse, ProcessDefinitionDetailResponse, ValidateBpmnResponse, MigratePreflightResponse } from '../../models';
import { VersionMigrationPolicy } from '../store/process-definition-deploy-form.action';

export interface ProcessDefinitionDeployFormState {
  file: File | null;

  deployStatus: OperationStatus;
  deployResult: ProcessDefinitionResponse | null;
  deployError: ApplicationError | null;

  validateStatus: OperationStatus;
  validateResult: ValidateBpmnResponse | null;
  validateError: ApplicationError | null;

  preflightStatus: OperationStatus;
  preflightResult: MigratePreflightResponse | null;
  preflightError: ApplicationError | null;

  parentProcess: ProcessDefinitionDetailResponse | null;
  parentProcessStatus: OperationStatus;
  parentProcessError: ApplicationError | null;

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
