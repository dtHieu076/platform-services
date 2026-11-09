import type { ApplicationError } from '../../../../core/http/http-error.util';
import type { OperationStatus } from '../../../../share/state/operation-status';
import type { DryRunResult, FailureDetail } from '../../models';

export interface ModalState {
  readonly open: boolean;
  readonly status: OperationStatus;
  readonly error: ApplicationError | null;
}

export interface ActionModalState extends ModalState {
  readonly actionId: string | null;
}

export interface DryRunModalState extends ModalState {
  readonly actionId: string | null;
  readonly result: DryRunResult | null;
}

export interface EvidenceViewerState {
  readonly open: boolean;
  readonly evidenceId: string | null;
}

export interface FailureDetailState {
  readonly status: OperationStatus;
  readonly currentId: string | null;
  readonly detail: FailureDetail | null;
  readonly error: ApplicationError | null;

  readonly approveModal: ActionModalState;
  readonly rejectModal: ActionModalState;
  readonly escalateModal: ModalState;
  readonly dryRunModal: DryRunModalState;
  readonly evidenceViewer: EvidenceViewerState;

  readonly verifyStatus: OperationStatus;
  readonly verifyError: ApplicationError | null;

  readonly agentRunApprovalStatus: OperationStatus;
  readonly agentRunApprovalError: ApplicationError | null;
}

export const initialFailureDetailState: FailureDetailState = {
  status: 'idle',
  currentId: null,
  detail: null,
  error: null,
  approveModal: { open: false, actionId: null, status: 'idle', error: null },
  rejectModal: { open: false, actionId: null, status: 'idle', error: null },
  escalateModal: { open: false, status: 'idle', error: null },
  dryRunModal: { open: false, actionId: null, status: 'idle', result: null, error: null },
  evidenceViewer: { open: false, evidenceId: null },
  verifyStatus: 'idle',
  verifyError: null,
  agentRunApprovalStatus: 'idle',
  agentRunApprovalError: null,
};
