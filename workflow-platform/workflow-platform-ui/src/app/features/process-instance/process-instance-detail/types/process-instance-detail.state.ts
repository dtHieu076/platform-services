import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
import { ProcessInstanceDetailResponse, ElementHistoryItem } from '../../models';
import {
  ProcessInstanceDetailTab,
  ProcessInstanceSummary,
  BpmnElementOption,
} from '../store/process-instance-detail.action';

export interface RealtimeState {
  /** Element đang chạy (pulse xanh dương) */
  activeElementIds: Set<string>;
  /** Element đã completed (xanh lá) */
  completedElementIds: Set<string>;
  /** Element bị terminated (đỏ) */
  terminatedElementIds: Set<string>;
  /** Element có incident đang mở (đỏ + badge) */
  incidentElementIds: Set<string>;
  /** Element vừa xong trong 1.5s gần đây (flash animation) */
  flashingElementIds: Set<string>;
  /** Job vừa completed/failed — dùng cho Story tab */
  recentJobs: Map<string, RealtimeJobEvent>;
  /** Variable mới nhất — dùng cho Data tab */
  latestVariables: Map<string, RealtimeVariableEvent>;
  /** Incident vừa mở — dùng cho Problems tab */
  recentIncidents: RealtimeIncidentEvent[];
  /** Kết nối WS đang active? */
  connected: boolean;
  elementMeta: Map<string, ElementRealtimeMeta>;
}

export interface RealtimeJobEvent {
  jobKey: number;
  elementId: string | null;
  elementInstanceKey: number | null;
  topicName: string | null;
  workerInstanceId: string | null;
  workerServiceId: string | null;
  workerServiceName: string | null;
  success: boolean;
  errorMessage: string | null;
  durationMs: number | null;
  occurredAt: string;
}

export interface RealtimeVariableEvent {
  variableName: string;
  newValue: unknown;
  scopeElementInstanceKey: number | null;
  occurredAt: string;
}

export interface RealtimeIncidentEvent {
  incidentId: string;
  incidentType: string | null;
  elementId: string | null;
  elementInstanceKey: number | null;
  message: string | null;
  occurredAt: string;
}

export interface ElementRealtimeMeta {
  readonly name: string | null;
  readonly type: string | null;
}

export const initialRealtimeState: RealtimeState = {
  activeElementIds: new Set<string>(),
  completedElementIds: new Set<string>(),
  terminatedElementIds: new Set<string>(),
  incidentElementIds: new Set<string>(),
  flashingElementIds: new Set<string>(),
  recentJobs: new Map<string, RealtimeJobEvent>(),
  latestVariables: new Map<string, RealtimeVariableEvent>(),
  recentIncidents: [],
  connected: false,
  elementMeta: new Map<string, ElementRealtimeMeta>(),
};

export interface DetailLoadState {
  status: OperationStatus;
  detail: ProcessInstanceDetailResponse | null;
  error: ApplicationError | null;
  currentId: string | null;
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
  activeTab: ProcessInstanceDetailTab;
  load: DetailLoadState;
  summaryPolling: SummaryPollingState;
  bpmn: BpmnDiagramState;
  suspendResume: SuspendResumeUiState;
  terminate: TerminateUiState;
  updateVariable: UpdateVariableUiState;
  moveToken: MoveTokenUiState;
  elementHistory: ElementHistoryState;
  selectedElementId: string | null;
  realtime: RealtimeState;
}

// ============================================================================
// INITIAL STATE
// ============================================================================

export const initialProcessInstanceDetailState: ProcessInstanceDetailState = {
  activeTab: 'story',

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

  realtime: initialRealtimeState,
};
