import { createFeature, createReducer, on } from '@ngrx/store';
import { AuditLogsActions } from './audit-logs.actions';
import { initialAuditLogsState } from '../types/audit-logs.state';

export const auditLogsFeature = createFeature({
  name: 'auditLogs',
  reducer: createReducer(
    initialAuditLogsState,
    on(AuditLogsActions.loadLogs, (state) => ({ ...state, status: 'loading' as const })),
    on(AuditLogsActions.loadLogsSuccess, (state, { logs }) => ({ ...state, status: 'success' as const, logs })),
    on(AuditLogsActions.loadLogsFailure, (state, { error }) => ({ ...state, status: 'error' as const, error }))
  )
});
