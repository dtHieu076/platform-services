import { ApplicationError } from '../../../../core/http/http-error.util';
import { OperationStatus } from '../../../../share/state/operation-status';
import {
  WebhookActionType,
  WebhookEndpointResponse,
  WebhookProvider,
} from '../../models';

export type WizardStep = 'provider' | 'config' | 'confirmation';

export interface PayloadMappingRow {
  readonly id: string;
  variable: string;
  path: string;
}

export interface WizardDraft {
  provider: WebhookProvider | null;

  name: string;
  description: string;
  ownerTeamId: string;
  checksumKey: string;

  actionType: WebhookActionType | null;
  targetProcessKey: string;
  targetMessageName: string;
  targetSignalName: string;

  payloadMapping: readonly PayloadMappingRow[];
  ipAllowlist: string;
  rateLimitPerMin: number;
}

export const initialWizardDraft: WizardDraft = {
  provider: null,
  name: '',
  description: '',
  ownerTeamId: '',
  checksumKey: '',
  actionType: null,
  targetProcessKey: '',
  targetMessageName: '',
  targetSignalName: '',
  payloadMapping: [],
  ipAllowlist: '',
  rateLimitPerMin: 100,
};

export interface EndpointWizardState {
  readonly step: WizardStep;
  readonly visitedSteps: readonly WizardStep[];
  readonly draft: WizardDraft;
  readonly submitStatus: OperationStatus;
  readonly submitError: ApplicationError | null;
  readonly createdEndpoint: WebhookEndpointResponse | null;
}

export const initialEndpointWizardState: EndpointWizardState = {
  step: 'provider',
  visitedSteps: ['provider'],
  draft: initialWizardDraft,
  submitStatus: 'idle',
  submitError: null,
  createdEndpoint: null,
};
