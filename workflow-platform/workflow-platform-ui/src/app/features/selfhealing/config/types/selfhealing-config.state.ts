import type { ApplicationError } from '../../../../core/http/http-error.util';
import type { OperationStatus } from '../../../../share/state/operation-status';
import type { LlmTestConnectionResult, SelfhealingConfig } from '../../models';

export type ConfigTab = 'llm' | 'policy' | 'redaction' | 'featureFlag' | 'autonomy';

export interface SelfhealingConfigState {
  readonly activeTab: ConfigTab;

  readonly configStatus: OperationStatus;
  readonly config: SelfhealingConfig | null;
  readonly configError: ApplicationError | null;

  readonly llmSaveStatus: OperationStatus;
  readonly llmSaveError: ApplicationError | null;

  readonly llmTestStatus: OperationStatus;
  readonly llmTestResult: LlmTestConnectionResult | null;
  readonly llmTestError: ApplicationError | null;

  readonly policySaveStatus: OperationStatus;
  readonly policySaveError: ApplicationError | null;

  readonly selectedProviderId: string | null;

  readonly redactionSaveStatus: OperationStatus;
  readonly redactionSaveError: ApplicationError | null;

  readonly featureFlagSaveStatus: OperationStatus;
  readonly featureFlagSaveError: ApplicationError | null;

  readonly autonomyProgressionStatus: OperationStatus;
  readonly autonomyProgression: import('../../models').AutonomyProgression | null;
  readonly autonomyProgressionError: ApplicationError | null;
}

export const initialSelfhealingConfigState: SelfhealingConfigState = {
  activeTab: 'llm',
  configStatus: 'idle',
  config: null,
  configError: null,

  llmSaveStatus: 'idle',
  llmSaveError: null,
  llmTestStatus: 'idle',
  llmTestResult: null,
  llmTestError: null,

  selectedProviderId: null,

  policySaveStatus: 'idle',
  policySaveError: null,
  redactionSaveStatus: 'idle',
  redactionSaveError: null,
  featureFlagSaveStatus: 'idle',
  featureFlagSaveError: null,

  autonomyProgressionStatus: 'idle',
  autonomyProgression: null,
  autonomyProgressionError: null,
};
