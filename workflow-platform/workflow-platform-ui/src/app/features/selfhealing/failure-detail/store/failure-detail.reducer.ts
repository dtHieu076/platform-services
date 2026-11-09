import { createFeatureSelector, createReducer, on } from '@ngrx/store';

import { FailureDetailActions } from './failure-detail.action';
import { FailureDetailState, initialFailureDetailState } from '../types/failure-detail.state';

export const failureDetailReducer = createReducer(
  initialFailureDetailState,

  on(FailureDetailActions.loadDetail, (state, { id }): FailureDetailState => ({
    ...state,
    status: 'loading',
    currentId: id,
    error: null,
  })),
  on(FailureDetailActions.loadDetailSuccess, (state, { detail }): FailureDetailState => ({
    ...state,
    status: 'succeeded',
    detail,
    error: null,
  })),
  on(FailureDetailActions.loadDetailFailure, (state, { error }): FailureDetailState => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(FailureDetailActions.refresh, (state): FailureDetailState => ({
    ...state,
    status: 'loading',
    error: null,
  })),

  // Approve
  on(FailureDetailActions.openApproveModal, (state, { actionId }): FailureDetailState => ({
    ...state,
    approveModal: { open: true, actionId, status: 'idle', error: null },
  })),
  on(FailureDetailActions.closeApproveModal, (state): FailureDetailState => ({
    ...state,
    approveModal: { ...state.approveModal, open: false },
  })),
  on(FailureDetailActions.approveAction, (state): FailureDetailState => ({
    ...state,
    approveModal: { ...state.approveModal, status: 'loading', error: null },
  })),
  on(FailureDetailActions.approveActionSuccess, (state, { detail }): FailureDetailState => ({
    ...state,
    detail,
    approveModal: { ...state.approveModal, open: false, status: 'succeeded' },
  })),
  on(FailureDetailActions.approveActionFailure, (state, { error }): FailureDetailState => ({
    ...state,
    approveModal: { ...state.approveModal, status: 'failed', error },
  })),

  // Reject
  on(FailureDetailActions.openRejectModal, (state, { actionId }): FailureDetailState => ({
    ...state,
    rejectModal: { open: true, actionId, status: 'idle', error: null },
  })),
  on(FailureDetailActions.closeRejectModal, (state): FailureDetailState => ({
    ...state,
    rejectModal: { ...state.rejectModal, open: false },
  })),
  on(FailureDetailActions.rejectAction, (state): FailureDetailState => ({
    ...state,
    rejectModal: { ...state.rejectModal, status: 'loading', error: null },
  })),
  on(FailureDetailActions.rejectActionSuccess, (state, { detail }): FailureDetailState => ({
    ...state,
    detail,
    rejectModal: { ...state.rejectModal, open: false, status: 'succeeded' },
  })),
  on(FailureDetailActions.rejectActionFailure, (state, { error }): FailureDetailState => ({
    ...state,
    rejectModal: { ...state.rejectModal, status: 'failed', error },
  })),

  // Escalate
  on(FailureDetailActions.openEscalateModal, (state): FailureDetailState => ({
    ...state,
    escalateModal: { open: true, status: 'idle', error: null },
  })),
  on(FailureDetailActions.closeEscalateModal, (state): FailureDetailState => ({
    ...state,
    escalateModal: { ...state.escalateModal, open: false },
  })),
  on(FailureDetailActions.escalate, (state): FailureDetailState => ({
    ...state,
    escalateModal: { ...state.escalateModal, status: 'loading', error: null },
  })),
  on(FailureDetailActions.escalateSuccess, (state, { detail }): FailureDetailState => ({
    ...state,
    detail,
    escalateModal: { ...state.escalateModal, open: false, status: 'succeeded' },
  })),
  on(FailureDetailActions.escalateFailure, (state, { error }): FailureDetailState => ({
    ...state,
    escalateModal: { ...state.escalateModal, status: 'failed', error },
  })),

  // Dry-run
  on(FailureDetailActions.openDryRunModal, (state, { actionId }): FailureDetailState => ({
    ...state,
    dryRunModal: { open: true, actionId, status: 'idle', result: null, error: null },
  })),
  on(FailureDetailActions.closeDryRunModal, (state): FailureDetailState => ({
    ...state,
    dryRunModal: { ...state.dryRunModal, open: false },
  })),
  on(FailureDetailActions.runDryRun, (state): FailureDetailState => ({
    ...state,
    dryRunModal: { ...state.dryRunModal, status: 'loading', error: null },
  })),
  on(FailureDetailActions.runDryRunSuccess, (state, { result }): FailureDetailState => ({
    ...state,
    dryRunModal: { ...state.dryRunModal, status: 'succeeded', result },
  })),
  on(FailureDetailActions.runDryRunFailure, (state, { error }): FailureDetailState => ({
    ...state,
    dryRunModal: { ...state.dryRunModal, status: 'failed', error },
  })),

  // Verify
  on(FailureDetailActions.verifyNow, (state): FailureDetailState => ({
    ...state,
    verifyStatus: 'loading',
    verifyError: null,
  })),
  on(FailureDetailActions.verifyNowSuccess, (state, { detail }): FailureDetailState => ({
    ...state,
    detail,
    verifyStatus: 'succeeded',
  })),
  on(FailureDetailActions.verifyNowFailure, (state, { error }): FailureDetailState => ({
    ...state,
    verifyStatus: 'failed',
    verifyError: error,
  })),

  // Evidence viewer
  on(FailureDetailActions.openEvidenceViewer, (state, { evidenceId }): FailureDetailState => ({
    ...state,
    evidenceViewer: { open: true, evidenceId },
  })),
  on(FailureDetailActions.closeEvidenceViewer, (state): FailureDetailState => ({
    ...state,
    evidenceViewer: { open: false, evidenceId: null },
  })),

  // Agent run approval
  on(FailureDetailActions.approveAgentRun, (state): FailureDetailState => ({
    ...state,
    agentRunApprovalStatus: 'loading',
    agentRunApprovalError: null,
  })),
  on(FailureDetailActions.approveAgentRunSuccess, (state): FailureDetailState => ({
    ...state,
    agentRunApprovalStatus: 'succeeded',
    agentRunApprovalError: null,
  })),
  on(FailureDetailActions.approveAgentRunFailure, (state, { error }): FailureDetailState => ({
    ...state,
    agentRunApprovalStatus: 'failed',
    agentRunApprovalError: error,
  })),

  on(FailureDetailActions.rejectAgentRun, (state): FailureDetailState => ({
    ...state,
    agentRunApprovalStatus: 'loading',
    agentRunApprovalError: null,
  })),
  on(FailureDetailActions.rejectAgentRunSuccess, (state): FailureDetailState => ({
    ...state,
    agentRunApprovalStatus: 'succeeded',
    agentRunApprovalError: null,
  })),
  on(FailureDetailActions.rejectAgentRunFailure, (state, { error }): FailureDetailState => ({
    ...state,
    agentRunApprovalStatus: 'failed',
    agentRunApprovalError: error,
  })),

  on(FailureDetailActions.reset, (): FailureDetailState => ({ ...initialFailureDetailState })),

  on(FailureDetailActions.reset, (): FailureDetailState => ({ ...initialFailureDetailState })),
);

export const selectFailureDetailState = createFeatureSelector<FailureDetailState>('failureDetail');
