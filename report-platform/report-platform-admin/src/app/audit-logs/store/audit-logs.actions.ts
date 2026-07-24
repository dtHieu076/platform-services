import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { AuditLog } from '../../shared/types/audit-log.model';

export const AuditLogsActions = createActionGroup({
  source: 'Audit Logs',
  events: {
    'Load Logs': props<{ filters?: { actorType?: string; action?: string; from?: string; to?: string } }>(),
    'Load Logs Success': props<{ logs: AuditLog[] }>(),
    'Load Logs Failure': props<{ error: string }>()
  }
});