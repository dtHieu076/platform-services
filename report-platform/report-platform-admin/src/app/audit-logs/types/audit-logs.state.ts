import { AuditLog } from '../../shared/types/audit-log.model';
import { LoadingState } from '../../shared/types/common.model';

export interface AuditLogsState {
  logs: AuditLog[];
  status: LoadingState;
  error: string | null;
}

export const initialAuditLogsState: AuditLogsState = {
  logs: [],
  status: 'idle',
  error: null
};
