import { createFeatureSelector, createReducer, on } from '@ngrx/store';

import { SelfhealingConfigActions } from './selfhealing-config.action';
import { SelfhealingConfigState, initialSelfhealingConfigState } from '../types/selfhealing-config.state';
import type { LlmProvider, SelfhealingConfig } from '../../models';

type Cfg = SelfhealingConfig | null;

function patchProviders(config: Cfg, updater: (list: readonly LlmProvider[]) => readonly LlmProvider[]): Cfg {
  if (!config) return config;
  return { ...config, llmProviders: updater(config.llmProviders) };
}

/** Mirror provider active → `config.llm` để panel đọc đúng giá trị. */
function mirrorActiveLlm(config: Cfg, active: LlmProvider): Cfg {
  if (!config) return config;
  return {
    ...config,
    llm: {
      enabled: active.enabled,
      provider: active.provider,
      baseUrl: active.baseUrl ?? '',
      model: active.model,
      apiKeyPrefix: active.apiKeyPrefix,
      timeoutMs: active.timeoutMs,
      cacheEnabled: active.cacheEnabled,
      budget: config.llm.budget, // giữ budget hiện tại (thuộc env config, không thuộc provider)
    },
  };
}

export const selfhealingConfigReducer = createReducer(
  initialSelfhealingConfigState,

  on(SelfhealingConfigActions.setActiveTab, (state, { tab }): SelfhealingConfigState => ({
    ...state,
    activeTab: tab,
  })),

  // ─── Load config ─────────────────────────────────────────────
  on(SelfhealingConfigActions.loadConfig, (state): SelfhealingConfigState => ({
    ...state,
    configStatus: 'loading',
    configError: null,
  })),
  on(SelfhealingConfigActions.loadConfigSuccess, (state, { config }): SelfhealingConfigState => {
    const isFirstLoad = state.config === null;
    let selectedId = state.selectedProviderId;

    // Lần đầu load: auto chọn active (hoặc provider đầu tiên)
    if (isFirstLoad && selectedId === null) {
      const active = config.llmProviders.find((p) => p.active);
      selectedId = active?.id ?? config.llmProviders[0]?.id ?? null;
    }

    // Nếu provider đã chọn bị xoá → fallback
    if (selectedId !== null && !config.llmProviders.some((p) => p.id === selectedId)) {
      const active = config.llmProviders.find((p) => p.active);
      selectedId = active?.id ?? config.llmProviders[0]?.id ?? null;
    }

    return {
      ...state,
      configStatus: 'succeeded',
      config,
      selectedProviderId: selectedId,
    };
  }),
  on(SelfhealingConfigActions.loadAutonomyProgression, (state): SelfhealingConfigState => ({
    ...state,
    autonomyProgressionStatus: 'loading',
    autonomyProgressionError: null,
  })),
  on(SelfhealingConfigActions.loadAutonomyProgressionSuccess, (state, { progression }): SelfhealingConfigState => ({
    ...state,
    autonomyProgressionStatus: 'succeeded',
    autonomyProgression: progression,
  })),
  on(SelfhealingConfigActions.loadAutonomyProgressionFailure, (state, { error }): SelfhealingConfigState => ({
    ...state,
    autonomyProgressionStatus: 'failed',
    autonomyProgressionError: error,
  })),
  on(SelfhealingConfigActions.loadConfigFailure, (state, { error }): SelfhealingConfigState => ({
    ...state,
    configStatus: 'failed',
    configError: error,
  })),
  on(SelfhealingConfigActions.updateAutonomyLevel, (state): SelfhealingConfigState => ({
    ...state,
    autonomyProgressionStatus: 'loading',
    autonomyProgressionError: null,
  })),
  on(SelfhealingConfigActions.updateAutonomyLevelSuccess, (state, { progression }): SelfhealingConfigState => ({
    ...state,
    autonomyProgressionStatus: 'succeeded',
    autonomyProgression: progression,
    autonomyProgressionError: null,
  })),
  on(SelfhealingConfigActions.updateAutonomyLevelFailure, (state, { error }): SelfhealingConfigState => ({
    ...state,
    autonomyProgressionStatus: 'failed',
    autonomyProgressionError: error,
  })),
  // ─── Provider CRUD (dùng chung llmSaveStatus) ────────────────
  on(
    SelfhealingConfigActions.createProvider,
    SelfhealingConfigActions.updateProvider,
    SelfhealingConfigActions.deleteProvider,
    SelfhealingConfigActions.activateProvider,
    (state): SelfhealingConfigState => ({
      ...state,
      llmSaveStatus: 'loading',
      llmSaveError: null,
    }),
  ),

  on(SelfhealingConfigActions.createProviderSuccess, (state, { provider }): SelfhealingConfigState => ({
    ...state,
    llmSaveStatus: 'succeeded',
    config: patchProviders(state.config, (list) => [...list, provider]),
    selectedProviderId: provider.id,
  })),

  on(SelfhealingConfigActions.updateProviderSuccess, (state, { provider }): SelfhealingConfigState => {
    const updated = patchProviders(state.config, (list) => list.map((p) => (p.id === provider.id ? provider : p)));
    return {
      ...state,
      llmSaveStatus: 'succeeded',
      config: provider.active ? mirrorActiveLlm(updated, provider) : updated,
    };
  }),

  on(SelfhealingConfigActions.deleteProviderSuccess, (state, { id }): SelfhealingConfigState => {
    const remaining = state.config?.llmProviders.filter((p) => p.id !== id) ?? [];
    const wasSelected = state.selectedProviderId === id;
    const fallback = remaining.find((p) => p.active) ?? remaining[0];
    return {
      ...state,
      llmSaveStatus: 'succeeded',
      config: patchProviders(state.config, (list) => list.filter((p) => p.id !== id)),
      selectedProviderId: wasSelected ? (fallback?.id ?? null) : state.selectedProviderId,
    };
  }),

  on(SelfhealingConfigActions.activateProviderSuccess, (state, { provider }): SelfhealingConfigState => {
    const updated = patchProviders(state.config, (list) => list.map((p) => ({ ...p, active: p.id === provider.id })));
    return {
      ...state,
      llmSaveStatus: 'succeeded',
      config: mirrorActiveLlm(updated, { ...provider, active: true }),
    };
  }),

  on(
    SelfhealingConfigActions.createProviderFailure,
    SelfhealingConfigActions.updateProviderFailure,
    SelfhealingConfigActions.deleteProviderFailure,
    SelfhealingConfigActions.activateProviderFailure,
    (state, { error }): SelfhealingConfigState => ({
      ...state,
      llmSaveStatus: 'failed',
      llmSaveError: error,
    }),
  ),

  // ─── Test connection ─────────────────────────────────────────
  on(SelfhealingConfigActions.testLlmConnection, (state): SelfhealingConfigState => ({
    ...state,
    llmTestStatus: 'loading',
    llmTestResult: null,
    llmTestError: null,
  })),
  on(SelfhealingConfigActions.testLlmConnectionSuccess, (state, { result }): SelfhealingConfigState => ({
    ...state,
    llmTestStatus: result.success ? 'succeeded' : 'failed',
    llmTestResult: result,
    llmTestError: result.success
      ? null
      : {
          code: 'LLM_TEST_FAILED',
          message: result.errorMessage ?? 'Connection failed',
        },
  })),
  on(SelfhealingConfigActions.testLlmConnectionFailure, (state, { error }): SelfhealingConfigState => ({
    ...state,
    llmTestStatus: 'failed',
    llmTestResult: null,
    llmTestError: error,
  })),

  // ─── Policy ──────────────────────────────────────────────────
  on(SelfhealingConfigActions.savePolicy, (state): SelfhealingConfigState => ({
    ...state,
    policySaveStatus: 'loading',
    policySaveError: null,
  })),
  on(SelfhealingConfigActions.savePolicySuccess, (state, { policy }): SelfhealingConfigState => ({
    ...state,
    policySaveStatus: 'succeeded',
    config: state.config ? { ...state.config, policy } : state.config,
  })),
  on(SelfhealingConfigActions.savePolicyFailure, (state, { error }): SelfhealingConfigState => ({
    ...state,
    policySaveStatus: 'failed',
    policySaveError: error,
  })),

  // ─── Redaction ───────────────────────────────────────────────
  on(SelfhealingConfigActions.saveRedaction, (state): SelfhealingConfigState => ({
    ...state,
    redactionSaveStatus: 'loading',
    redactionSaveError: null,
  })),
  on(SelfhealingConfigActions.saveRedactionSuccess, (state, { redaction }): SelfhealingConfigState => ({
    ...state,
    redactionSaveStatus: 'succeeded',
    config: state.config ? { ...state.config, redaction } : state.config,
  })),
  on(SelfhealingConfigActions.saveRedactionFailure, (state, { error }): SelfhealingConfigState => ({
    ...state,
    redactionSaveStatus: 'failed',
    redactionSaveError: error,
  })),

  // ─── Feature flag ────────────────────────────────────────────
  on(SelfhealingConfigActions.saveFeatureFlag, (state): SelfhealingConfigState => ({
    ...state,
    featureFlagSaveStatus: 'loading',
    featureFlagSaveError: null,
  })),
  on(SelfhealingConfigActions.saveFeatureFlagSuccess, (state, { featureFlag }): SelfhealingConfigState => ({
    ...state,
    featureFlagSaveStatus: 'succeeded',
    config: state.config ? { ...state.config, featureFlag } : state.config,
  })),
  on(SelfhealingConfigActions.saveFeatureFlagFailure, (state, { error }): SelfhealingConfigState => ({
    ...state,
    featureFlagSaveStatus: 'failed',
    featureFlagSaveError: error,
  })),

  on(SelfhealingConfigActions.reset, (): SelfhealingConfigState => ({
    ...initialSelfhealingConfigState,
  })),

  on(SelfhealingConfigActions.selectProvider, (state, { id }): SelfhealingConfigState => ({
    ...state,
    selectedProviderId: id,
  })),
);

export const selectSelfhealingConfigState = createFeatureSelector<SelfhealingConfigState>('selfhealingConfig');
