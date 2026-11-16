import { ApplicationError } from '../../../../core/http/http-error.util';

import { createActionGroup, emptyProps, props } from '@ngrx/store';

import {
  AssignableServiceOption,
  AssignableWebhookOption,
  BpmnFinding,
  BpmnReview,
  DeployProcessDefinitionRequest,
  MigratePreflightResponse,
  ProcessDefinitionDetailResponse,
  ProcessDefinitionMigrationPolicy,
  ValidateBpmnResponse,
} from '../../models';

export type VersionMigrationPolicy = ProcessDefinitionMigrationPolicy;

export const ProcessDefinitionDeployFormActions = createActionGroup({
  source: 'ProcessDefinitionDeployForm',

  events: {
    // File management
    'Set File': props<{ file: File }>(),
    'Clear File': emptyProps(),

    // BPMN validation
    Validate: props<{ file: File }>(),
    'Validate Success': props<{ response: ValidateBpmnResponse }>(),
    'Validate Failure': props<{ error: ApplicationError }>(),
    'Reset Validate': emptyProps(),

    // Assignable Service lookup
    'Load Assignable Services': emptyProps(),
    'Load Assignable Services Success': props<{ services: AssignableServiceOption[] }>(),
    'Load Assignable Services Failure': props<{ error: ApplicationError }>(),
    'Reset Assignable Services': emptyProps(),

    // Topic assignment
    'Set Topic Service Assignment': props<{ topicName: string; serviceId: string }>(),
    'Clear Topic Service Assignment': props<{ topicName: string }>(),
    'Reset Topic Assignments': emptyProps(),

    // Deploy new Process Definition
    Deploy: props<{ file: File; request: DeployProcessDefinitionRequest }>(),
    'Deploy Success': props<{ response: ProcessDefinitionDetailResponse }>(),
    'Deploy Failure': props<{ error: ApplicationError; agentReviewId?: string | null }>(),

    'Load Deploy Failure Review': props<{ reviewId: string }>(),
    'Load Deploy Failure Review Success': props<{ review: BpmnReview }>(),
    'Load Deploy Failure Review Failure': props<{ error: ApplicationError }>(),
    'Reset Deploy Failure Review': emptyProps(),

    // Full check (includes assignments) — used when user clicks "Check" with complete form
    'Full Check': props<{ file: File; request: DeployProcessDefinitionRequest }>(),
    'Full Check Success': props<{ response: ValidateBpmnResponse }>(),
    'Full Check Failure': props<{ error: ApplicationError }>(),

    // Clear agent findings when user re-uploads file
    'Clear Agent Findings': emptyProps(),

    // Store agent findings fetched from reviewId
    'Load Agent Findings': props<{ reviewId: string }>(),
    'Load Agent Findings Success': props<{ findings: BpmnFinding[]; summary: string | null }>(),
    'Load Agent Findings Failure': props<{ error: ApplicationError }>(),

    'Accept Agent Finding': props<{ findingId: string }>(),
    'Accept Agent Finding Success': props<{ finding: BpmnFinding }>(),
    'Accept Agent Finding Failure': props<{ error: ApplicationError }>(),

    'Dismiss Agent Finding': props<{ findingId: string }>(),
    'Dismiss Agent Finding Success': props<{ finding: BpmnFinding }>(),
    'Dismiss Agent Finding Failure': props<{ error: ApplicationError }>(),

    // Apply Patch
    'Apply Agent Patch': props<{ findingId: string }>(),
    'Apply Agent Patch Success': props<{ findingId: string; newBpmnXml: string; fileName: string }>(),
    'Apply Agent Patch Failure': props<{ error: ApplicationError }>(),

    // Deploy new version
    'Deploy New Version': props<{
      processDefinitionId: string;
      file: File;
      request: DeployProcessDefinitionRequest;
      migrationPolicy: VersionMigrationPolicy;
    }>(),
    'Deploy New Version Success': props<{
      response: ProcessDefinitionDetailResponse;
      migrationPolicy: VersionMigrationPolicy;
    }>(),
    'Deploy New Version Failure': props<{ error: ApplicationError }>(),

    // Migration preflight
    'Load Preflight Check': props<{
      id: string;
      file: File;
      targetVersion?: number;
    }>(),
    'Load Preflight Check Success': props<{ response: MigratePreflightResponse }>(),
    'Load Preflight Check Failure': props<{ error: ApplicationError }>(),
    'Reset Preflight Check': emptyProps(),

    // Parent Process context
    'Load Parent Process': props<{ id: string }>(),
    'Load Parent Process Success': props<{ response: ProcessDefinitionDetailResponse }>(),
    'Load Parent Process Failure': props<{ error: ApplicationError }>(),

    // Configuration state
    'Set Migration Policy': props<{ policy: VersionMigrationPolicy }>(),
    Reset: emptyProps(),

    // Webhook lookup
    'Load Assignable Webhooks': emptyProps(),
    'Load Assignable Webhooks Success': props<{ webhooks: AssignableWebhookOption[] }>(),
    'Load Assignable Webhooks Failure': props<{ error: ApplicationError }>(),
    'Reset Assignable Webhooks': emptyProps(),

    // Webhook assignments
    'Set Webhook Assignment': props<{ elementId: string; webhookId: string }>(),
    'Clear Webhook Assignment': props<{ elementId: string }>(),
    'Reset Webhook Assignments': emptyProps(),
  },
});
