import { createFeature, createReducer, on } from '@ngrx/store';
import { DeadLettersActions } from './dead-letters.actions';
import { initialDeadLettersState } from '../types/dead-letters.state';

export const deadLettersFeature = createFeature({
  name: 'deadLetters',
  reducer: createReducer(
    initialDeadLettersState,
    on(DeadLettersActions.loadRecords, (state) => ({ ...state, status: 'loading' as const })),
    on(DeadLettersActions.loadRecordsSuccess, (state, { records }) => ({ ...state, status: 'success' as const, records })),
    on(DeadLettersActions.loadRecordsFailure, (state, { error }) => ({ ...state, status: 'error' as const, error })),
    on(DeadLettersActions.retryRecordSuccess, (state, { id }) => ({
      ...state,
      records: state.records.map(r => r.id === id ? { ...r, status: 'RETRIED' as const } : r)
    })),
    on(DeadLettersActions.discardRecordSuccess, (state, { id }) => ({
      ...state,
      records: state.records.map(r => r.id === id ? { ...r, status: 'DISCARDED' as const } : r)
    }))
  )
});
