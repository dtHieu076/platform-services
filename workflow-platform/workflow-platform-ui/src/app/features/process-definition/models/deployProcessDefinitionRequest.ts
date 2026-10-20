import { TopicServiceAssignmentRequest } from './topicServiceAssignmentRequest';
import { WebhookAssignment } from './webhookAssignment';

export type ProcessDefinitionDeploySource = 'MANUAL';

export type ProcessDefinitionMigrationPolicy = 'KEEP_OLD' | 'MIGRATE';

export interface DeployProcessDefinitionRequest {
  name: string;
  ownerTeamId: string;
  changeSummary?: string;
  migrationPolicy: ProcessDefinitionMigrationPolicy;
  deploySource: ProcessDefinitionDeploySource;
  topicAssignments: TopicServiceAssignmentRequest[];
  webhookAssignments: WebhookAssignment[];
}
