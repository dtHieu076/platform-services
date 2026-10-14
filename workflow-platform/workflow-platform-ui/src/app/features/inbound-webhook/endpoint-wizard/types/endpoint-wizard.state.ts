import { ApplicationError } from '../../../../core/http/http-error.util';
import { OperationStatus } from '../../../../share/state/operation-status';
import { WebhookActionType, WebhookEndpointCreatedResponse, WebhookProvider } from '../../models';

/** Bước hiện tại của wizard. */
export type WizardStep = 'provider' | 'config' | 'confirmation';

/** Mapping table dạng mảng để dễ bind vào form (giữ thứ tự + cho phép add/remove). */
export interface PayloadMappingRow {
  readonly id: string;
  variable: string;
  path: string;
}

/** Draft data tích lũy qua 3 bước. */
export interface WizardDraft {
  // Step 1
  provider: WebhookProvider | null;

  // Step 2 — basic info
  name: string;
  description: string;
  ownerTeamId: string;

  // Step 2 — action
  actionType: WebhookActionType | null;
  targetProcessKey: string;
  targetMessageName: string;
  targetSignalName: string;

  // Step 2 — advanced
  payloadMapping: readonly PayloadMappingRow[];
  ipAllowlist: string;
  rateLimitPerMin: number;
}

export const initialWizardDraft: WizardDraft = {
  provider: null,
  name: '',
  description: '',
  ownerTeamId: '',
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

  /** Đánh dấu step đã visit — dùng để render step indicator. */
  readonly visitedSteps: readonly WizardStep[];

  readonly draft: WizardDraft;

  /** Submit status cho bước cuối. */
  readonly submitStatus: OperationStatus;
  readonly submitError: ApplicationError | null;

  /** Kết quả tạo endpoint (chứa checksumKey show-once). */
  readonly createdEndpoint: WebhookEndpointCreatedResponse | null;
}

export const initialEndpointWizardState: EndpointWizardState = {
  step: 'provider',
  visitedSteps: ['provider'],
  draft: initialWizardDraft,
  submitStatus: 'idle',
  submitError: null,
  createdEndpoint: null,
};
