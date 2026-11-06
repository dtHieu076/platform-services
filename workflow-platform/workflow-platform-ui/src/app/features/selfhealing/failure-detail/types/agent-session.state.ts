import type { ApplicationError } from '../../../../core/http/http-error.util';
import type { OperationStatus } from '../../../../share/state/operation-status';
import type { AgentSession } from '../../models';

export interface AgentSessionState {
  readonly status: OperationStatus;
  readonly currentFailureId: string | null;
  readonly sessions: readonly AgentSession[];
  readonly selectedSessionId: string | null;
  readonly error: ApplicationError | null;

  readonly detailStatus: OperationStatus;
  readonly detail: AgentSession | null;
  readonly detailError: ApplicationError | null;

  readonly actionStatus: OperationStatus;
  readonly actionError: ApplicationError | null;
}

export const initialAgentSessionState: AgentSessionState = {
  status: 'idle',
  currentFailureId: null,
  sessions: [],
  selectedSessionId: null,
  error: null,

  detailStatus: 'idle',
  detail: null,
  detailError: null,

  actionStatus: 'idle',
  actionError: null,
};