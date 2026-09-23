import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { DeployProcessDefinitionRequest, ProcessDefinitionResponse, ValidateBpmnResponse, ProcessDefinitionDetailResponse, MigratePreflightResponse } from '../../models';

export type VersionMigrationPolicy = 'keep_old' | 'migrate';

export const ProcessDefinitionDeployFormActions = createActionGroup({
  source: 'ProcessDefinitionDeployForm',
  events: {
    // --- File Management ---
    'Set File': props<{ file: File }>(),
    'Clear File': emptyProps(),

    // --- Validate BPMN (US-009) ---
    'Validate': props<{ file: File }>(),
    'Validate Success': props<{ response: ValidateBpmnResponse }>(),
    'Validate Failure': props<{ error: ApplicationError }>(),
    'Reset Validate': emptyProps(),

    // --- Deploy New Process (US-001) ---
    'Deploy': props<{ file: File; request: DeployProcessDefinitionRequest }>(),
    'Deploy Success': props<{ response: ProcessDefinitionResponse }>(),
    'Deploy Failure': props<{ error: ApplicationError }>(),

    // --- Deploy New Version (US-004) ---
    'Deploy New Version': props<{
      processDefinitionId: string;
      file: File;
      request: DeployProcessDefinitionRequest;
      migrationPolicy: VersionMigrationPolicy;
    }>(),
    'Deploy New Version Success': props<{
      response: ProcessDefinitionResponse;
      migrationPolicy: VersionMigrationPolicy;
    }>(),
    'Deploy New Version Failure': props<{ error: ApplicationError }>(),

    // --- Preflight Migration Check (US-004 Scenario 4) ---
    'Load Preflight Check': props<{ id: string; file: File; targetVersion?: number }>(),
    'Load Preflight Check Success': props<{ response: MigratePreflightResponse }>(),
    'Load Preflight Check Failure': props<{ error: ApplicationError }>(),
    'Reset Preflight Check': emptyProps(),

    // --- Load Context Parent (Khi nâng cấp version mới) ---
    'Load Parent Process': props<{ id: string }>(),
    'Load Parent Process Success': props<{ response: ProcessDefinitionDetailResponse }>(),
    'Load Parent Process Failure': props<{ error: ApplicationError }>(),

    // --- Config State ---
    'Set Migration Policy': props<{ policy: VersionMigrationPolicy }>(),
    'Reset': emptyProps(),
  },
});
