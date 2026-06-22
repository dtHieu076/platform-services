import { createFeature, createReducer, on } from '@ngrx/store';
import { ProviderActions } from './providers.actions';
import { initialProviderState } from '../types/provider.state';

export const providersFeature = createFeature({
  name: 'providers',
  reducer: createReducer(
    initialProviderState,
    on(ProviderActions.loadProviders, (state) => ({ ...state, status: 'loading' as const })),
    on(ProviderActions.loadProvidersSuccess, (state, { providers }) => ({ ...state, status: 'success' as const, providers })),
    on(ProviderActions.loadProvidersFailure, (state, { error }) => ({ ...state, status: 'error' as const, error })),
    on(ProviderActions.registerProviderSuccess, (state, { provider }) => ({ ...state, providers: [...state.providers, provider] })),
    on(ProviderActions.regenerateKeySuccess, (state, { id, apiKeyPrefix }) => ({
      ...state,
      providers: state.providers.map(p => p.id === id ? { ...p, apiKeyPrefix } : p)
    }))
  )
});
