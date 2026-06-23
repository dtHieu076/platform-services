import { createFeature, createReducer, on } from '@ngrx/store';
import { ConsumerActions } from './consumers.actions';
import { initialConsumerState } from '../types/consumer.state';

export const consumersFeature = createFeature({
  name: 'consumers',
  reducer: createReducer(
    initialConsumerState,
    on(ConsumerActions.loadConsumers, (state) => ({ ...state, status: 'loading' as const })),
    on(ConsumerActions.loadConsumersSuccess, (state, { consumers }) => ({ ...state, status: 'success' as const, consumers })),
    on(ConsumerActions.loadConsumersFailure, (state, { error }) => ({ ...state, status: 'error' as const, error })),
    on(ConsumerActions.registerConsumerSuccess, (state, { consumer }) => ({ ...state, consumers: [...state.consumers, consumer] })),
    on(ConsumerActions.regenerateKeySuccess, (state, { id, apiKeyPrefix }) => ({
      ...state,
      consumers: state.consumers.map(c => c.id === id ? { ...c, apiKeyPrefix } : c)
    }))
  )
});
