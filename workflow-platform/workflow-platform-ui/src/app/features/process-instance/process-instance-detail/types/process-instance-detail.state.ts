import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
import { ProcessInstanceDetailResponse, ElementHistoryItem } from '../../models';
import {
  ProcessInstanceDetailTab,
  ProcessInstanceSummary,
  BpmnElementOption,
} from '../store/process-instance-detail.action';

// ============================================================================
// Sub-state slices — tách rời theo từng loại action ghi
// ============================================================================

/** US-013: Load & Refresh Detail */
export interface DetailLoadState {
  status: OperationStatus;
  detail: ProcessInstanceDetailResponse | null;
  error: ApplicationError | null;
  currentId: string | null;
  // Ghi nhớ lựa chọn include cho Refresh Detail dùng lại
  includeVariables: boolean;
  includeActiveElements: boolean;
}

/** US-020 MR: Auto-refresh Summary Polling */
export interface SummaryPollingState {
  polling: boolean;
  intervalMs: number;
  lastSummary: ProcessInstanceSummary | null;
  lastError: ApplicationError | null;
  tabHidden: boolean;
}

/** US-019 MR: BPMN Diagram */
export interface BpmnDiagramState {
  status: OperationStatus;
  xml: string | null;
  error: ApplicationError | null;
  // US-019/S4: element được chọn/hover trên diagram
  selectedElementId: string | null;
  selectedElementName: string | null;
}

/** US-014: Suspend / Resume — chia sẻ chung 1 slot action */
export interface SuspendResumeUiState {
  actionStatus: OperationStatus;
  actionError: ApplicationError | null;
  lastAction: 'suspend' | 'resume' | null;
}

/** US-015: Terminate */
export interface TerminateUiState {
  modalOpen: boolean;
  actionStatus: OperationStatus;
  actionError: ApplicationError | null;
}

/** US-017: Update Variable */
export interface UpdateVariableUiState {
  modalOpen: boolean;
  // Prefill khi mở từ link "Sửa" ở tab Biến
  prefillVariableName: string | null;
  prefillScopeElementInstanceKey: number | null;
  prefillVariableType: string | null;

  actionStatus: OperationStatus;
  actionError: ApplicationError | null;
}

/** US-018: Move Token */
export interface MoveTokenUiState {
  modalOpen: boolean;
  // Prefill từ trigger (bảng active elements hoặc BPMN diagram)
  prefillFromElementInstanceKey: number | null;
  prefillFromElementId: string | null;
  prefillToElementId: string | null;

  // US-018/S2 MỚI: dropdown target elements
  targetElements: BpmnElementOption[];
  targetElementsStatus: OperationStatus;
  targetElementsError: ApplicationError | null;

  actionStatus: OperationStatus;
  actionError: ApplicationError | null;
}

export interface ElementHistoryState {
  status: OperationStatus;
  elements: ElementHistoryItem[];
  error: ApplicationError | null;
}

// ============================================================================
// ROOT STATE
// ============================================================================

export interface ProcessInstanceDetailState {
  // US-013 MỚI: 5 tab (thêm 'diagram')
  activeTab: ProcessInstanceDetailTab;

  load: DetailLoadState;
  summaryPolling: SummaryPollingState;
  bpmn: BpmnDiagramState;

  suspendResume: SuspendResumeUiState;
  terminate: TerminateUiState;
  updateVariable: UpdateVariableUiState;
  moveToken: MoveTokenUiState;

  // NEW
  elementHistory: ElementHistoryState;
  selectedElementId: string | null;
}

// ============================================================================
// INITIAL STATE
// ============================================================================

export const initialProcessInstanceDetailState: ProcessInstanceDetailState = {
  activeTab: 'overview',

  load: {
    status: 'idle',
    detail: null,
    error: null,
    currentId: null,
    includeVariables: true,
    includeActiveElements: true,
  },

  summaryPolling: {
    polling: false,
    intervalMs: 10_000,
    lastSummary: null,
    lastError: null,
    tabHidden: false,
  },

  bpmn: {
    status: 'idle',
    xml: null,
    error: null,
    selectedElementId: null,
    selectedElementName: null,
  },

  suspendResume: {
    actionStatus: 'idle',
    actionError: null,
    lastAction: null,
  },

  terminate: {
    modalOpen: false,
    actionStatus: 'idle',
    actionError: null,
  },

  updateVariable: {
    modalOpen: false,
    prefillVariableName: null,
    prefillScopeElementInstanceKey: null,
    prefillVariableType: null,
    actionStatus: 'idle',
    actionError: null,
  },

  moveToken: {
    modalOpen: false,
    prefillFromElementInstanceKey: null,
    prefillFromElementId: null,
    prefillToElementId: null,
    targetElements: [],
    targetElementsStatus: 'idle',
    targetElementsError: null,
    actionStatus: 'idle',
    actionError: null,
  },

  elementHistory: {
    status: 'idle',
    elements: [],
    error: null,
  },
  selectedElementId: null,
};
