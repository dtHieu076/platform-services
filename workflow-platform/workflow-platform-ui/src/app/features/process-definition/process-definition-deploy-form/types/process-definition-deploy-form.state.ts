import { ApplicationError } from '../../../../core/http/http-error.util';

import { OperationStatus } from '../../../../share/state/operation-status';

import {
  AssignableServiceOption,
  AssignableWebhookOption,
  BpmnFinding,
  BpmnReview,
  MigratePreflightResponse,
  ProcessDefinitionDetailResponse,
  ValidateBpmnResponse,
} from '../../models';
import { VersionMigrationPolicy } from '../store/process-definition-deploy-form.action';

import { TopicServiceAssignmentMap } from './process-definition-deploy-form.interface';

export interface ProcessDefinitionDeployFormState {
  file: File | null;

  deployStatus: OperationStatus;
  deployResult: ProcessDefinitionDetailResponse | null;
  deployError: ApplicationError | null;

  validateStatus: OperationStatus;
  validateResult: ValidateBpmnResponse | null;
  validateError: ApplicationError | null;

  assignableServicesStatus: OperationStatus;
  assignableServices: AssignableServiceOption[];
  assignableServicesError: ApplicationError | null;

  topicAssignments: TopicServiceAssignmentMap;

  preflightStatus: OperationStatus;
  preflightResult: MigratePreflightResponse | null;
  preflightError: ApplicationError | null;

  parentProcess: ProcessDefinitionDetailResponse | null;
  parentProcessStatus: OperationStatus;
  parentProcessError: ApplicationError | null;

  migrationPolicy: VersionMigrationPolicy;

  // Webhook lookup state
  webhookListStatus: OperationStatus;
  webhookList: AssignableWebhookOption[];
  webhookListError: ApplicationError | null;

  // Map elementId → webhookEndpointId | null
  webhookAssignments: Readonly<Record<string, string | null>>;

  // Agent findings from check
  agentFindingsStatus: OperationStatus;
  agentFindings: BpmnFinding[];
  agentFindingsSummary: string | null;
  agentFindingsError: ApplicationError | null;

  deployFailureReview: BpmnReview | null;
  deployFailureReviewStatus: OperationStatus;
  deployFailureReviewError: ApplicationError | null;
}

export const initialProcessDefinitionDeployFormState: ProcessDefinitionDeployFormState = {
  file: null,

  deployStatus: 'idle',
  deployResult: null,
  deployError: null,

  validateStatus: 'idle',
  validateResult: null,
  validateError: null,

  assignableServicesStatus: 'idle',
  assignableServices: [],
  assignableServicesError: null,

  topicAssignments: {},

  preflightStatus: 'idle',
  preflightResult: null,
  preflightError: null,

  parentProcess: null,
  parentProcessStatus: 'idle',
  parentProcessError: null,

  migrationPolicy: 'KEEP_OLD',

  webhookListStatus: 'idle',
  webhookList: [],
  webhookListError: null,
  webhookAssignments: {},

  agentFindingsStatus: 'idle',
  agentFindings: [],
  agentFindingsSummary: null,
  agentFindingsError: null,

  deployFailureReview: null,
  deployFailureReviewStatus: 'idle',
  deployFailureReviewError: null,
};
