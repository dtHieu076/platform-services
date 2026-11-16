import { createActionGroup, emptyProps, props } from '@ngrx/store';

import type { ApplicationError } from '../../../../core/http/http-error.util';
import type {
  CreateLlmProviderPayload,
  LlmProvider,
  LlmTestConnectionResult,
  PolicyConfig,
  RedactionConfig,
  SelfhealingFeatureFlag,
  SelfhealingConfig,
  UpdateLlmProviderPayload,
} from '../../models';
import type { ConfigTab } from '../types/selfhealing-config.state';

export interface LlmConfigUpdatePayload {
  enabled: boolean;
  provider: string;
  model: string;
  baseUrl: string;
  apiKeyPrefix: string | null;
  timeoutMs: number;
  cacheEnabled: boolean;
  budget: { maxTokens: number; maxCallsPerMinute: number; maxCallsPerDay: number };
  apiKey?: string;
}

export const SelfhealingConfigActions = createActionGroup({
  source: 'SelfhealingConfig',
  events: {
    'Load Config': emptyProps(),
    'Load Config Success': props<{ config: SelfhealingConfig }>(),
    'Load Config Failure': props<{ error: ApplicationError }>(),

    'Set Active Tab': props<{ tab: ConfigTab }>(),

    // ─── LLM Provider CRUD (thay saveLlmConfig cũ) ────────────
    'Create Provider': props<{ payload: CreateLlmProviderPayload }>(),
    'Create Provider Success': props<{ provider: LlmProvider }>(),
    'Create Provider Failure': props<{ error: ApplicationError }>(),

    'Update Provider': props<{ id: string; payload: UpdateLlmProviderPayload }>(),
    'Update Provider Success': props<{ provider: LlmProvider }>(),
    'Update Provider Failure': props<{ error: ApplicationError }>(),

    'Delete Provider': props<{ id: string }>(),
    'Delete Provider Success': props<{ id: string }>(),
    'Delete Provider Failure': props<{ error: ApplicationError }>(),

    'Activate Provider': props<{ id: string }>(),
    'Activate Provider Success': props<{ provider: LlmProvider }>(),
    'Activate Provider Failure': props<{ error: ApplicationError }>(),

    'Load Autonomy Progression': emptyProps(),
    'Load Autonomy Progression Success': props<{ progression: import('../../models').AutonomyProgression }>(),
    'Load Autonomy Progression Failure': props<{ error: ApplicationError }>(),

    'Update Autonomy Level': props<{ level: number }>(),
    'Update Autonomy Level Success': props<{ progression: import('../../models').AutonomyProgression }>(),
    'Update Autonomy Level Failure': props<{ error: ApplicationError }>(),

    'Select Provider': props<{ id: string | null }>(),

    // ─── Test connection ───────────────────────────────────────
    'Test Llm Connection': props<
      | {
          adhoc?: {
            provider?: string;
            baseUrl?: string;
            model?: string;
            apiKey?: string;
            timeoutMs?: number;
            temperature?: number;
          };
        }
      | undefined
    >(),
    'Test Llm Connection Success': props<{ result: LlmTestConnectionResult }>(),
    'Test Llm Connection Failure': props<{ error: ApplicationError }>(),

    // ─── Policy / Redaction / Flag (1.7) ───────────────────────
    'Save Policy': props<{ payload: PolicyConfig }>(),
    'Save Policy Success': props<{ policy: PolicyConfig }>(),
    'Save Policy Failure': props<{ error: ApplicationError }>(),

    'Save Redaction': props<{ payload: RedactionConfig }>(),
    'Save Redaction Success': props<{ redaction: RedactionConfig }>(),
    'Save Redaction Failure': props<{ error: ApplicationError }>(),

    'Save Feature Flag': props<{ payload: SelfhealingFeatureFlag }>(),
    'Save Feature Flag Success': props<{ featureFlag: SelfhealingFeatureFlag }>(),
    'Save Feature Flag Failure': props<{ error: ApplicationError }>(),

    Reset: emptyProps(),
  },
});
