import { createReducer, on } from '@ngrx/store';
import {
  ProcessInstanceDetailState,
  initialProcessInstanceDetailState,
  initialRealtimeState,
} from '../types/process-instance-detail.state';
import { ProcessInstanceDetailActions } from './process-instance-detail.action';

export const processInstanceDetailReducer = createReducer(
  initialProcessInstanceDetailState,

  // ==========================================================================
  // US-013: Load Detail
  // ==========================================================================
  on(ProcessInstanceDetailActions.loadDetail, (state, { id, includeVariables, includeActiveElements }) => ({
    ...state,
    load: {
      ...state.load,
      status: 'loading' as const,
      error: null,
      currentId: id,
      includeVariables: includeVariables ?? state.load.includeVariables,
      includeActiveElements: includeActiveElements ?? state.load.includeActiveElements,
    },
  })),

  on(ProcessInstanceDetailActions.loadDetailSuccess, (state, { response }) => ({
    ...state,
    load: {
      ...state.load,
      status: 'succeeded' as const,
      detail: response,
      error: null,
    },
  })),

  on(ProcessInstanceDetailActions.loadDetailFailure, (state, { error }) => ({
    ...state,
    load: { ...state.load, status: 'failed' as const, error },
  })),

  // Refresh Detail / Retry — reducer no-op, effect sẽ dispatch loadDetail
  on(ProcessInstanceDetailActions.refreshDetail, (state) => state),
  on(ProcessInstanceDetailActions.retryLoadDetail, (state) => state),

  // ==========================================================================
  // Tab navigation
  // ==========================================================================
  on(ProcessInstanceDetailActions.setActiveTab, (state, { tab }) => ({
    ...state,
    activeTab: tab,
  })),

  // ==========================================================================
  // US-020 MR: Auto-refresh Summary Polling
  // ==========================================================================
  on(ProcessInstanceDetailActions.startSummaryPolling, (state, { intervalMs }) => ({
    ...state,
    summaryPolling: {
      ...state.summaryPolling,
      polling: true,
      intervalMs,
      lastError: null,
    },
  })),

  on(ProcessInstanceDetailActions.stopSummaryPolling, (state) => ({
    ...state,
    summaryPolling: { ...state.summaryPolling, polling: false },
  })),

  on(ProcessInstanceDetailActions.pollSummary, (state) => state),

  on(ProcessInstanceDetailActions.pollSummarySuccess, (state, { summary }) => ({
    ...state,
    summaryPolling: {
      ...state.summaryPolling,
      lastSummary: summary,
      lastError: null,
    },
    // Cập nhật status trên detail hiện có (giữ counts do detail hiển thị theo mảng dữ liệu chi tiết)
    load: state.load.detail
      ? {
          ...state.load,
          detail: {
            ...state.load.detail,
            status: summary.status,
            endTime: summary.endTime ?? state.load.detail.endTime,
          },
        }
      : state.load,
  })),

  on(ProcessInstanceDetailActions.pollSummaryFailure, (state, { error }) => ({
    ...state,
    summaryPolling: { ...state.summaryPolling, lastError: error },
  })),

  // US-020/S1: reducer chỉ đánh dấu "đã detect"; effect sẽ dispatch refreshDetail
  on(ProcessInstanceDetailActions.summaryDetectedChange, (state) => state),

  // US-020/S2: cập nhật tabHidden — effect sẽ start/stop polling tương ứng
  on(ProcessInstanceDetailActions.tabVisibilityChanged, (state, { hidden }) => ({
    ...state,
    summaryPolling: { ...state.summaryPolling, tabHidden: hidden },
  })),

  // ==========================================================================
  // US-019 MR: BPMN Diagram
  // ==========================================================================
  on(ProcessInstanceDetailActions.loadBPMN, (state) => ({
    ...state,
    bpmn: { ...state.bpmn, status: 'loading' as const, error: null },
  })),

  on(ProcessInstanceDetailActions.loadBPMNSuccess, (state, { xml }) => ({
    ...state,
    bpmn: {
      ...state.bpmn,
      status: 'succeeded' as const,
      xml,
      error: null,
    },
  })),

  on(ProcessInstanceDetailActions.loadBPMNFailure, (state, { error }) => ({
    ...state,
    bpmn: { ...state.bpmn, status: 'failed' as const, error },
  })),

  on(ProcessInstanceDetailActions.selectBPMNElement, (state, { elementId, elementName }) => ({
    ...state,
    bpmn: {
      ...state.bpmn,
      selectedElementId: elementId,
      selectedElementName: elementName ?? null,
    },
  })),

  // ==========================================================================
  // US-014: Suspend / Resume
  // ==========================================================================
  on(ProcessInstanceDetailActions.suspend, (state) => ({
    ...state,
    suspendResume: {
      ...state.suspendResume,
      actionStatus: 'loading' as const,
      actionError: null,
      lastAction: 'suspend' as const,
    },
  })),

  on(ProcessInstanceDetailActions.suspendSuccess, (state, { response }) => ({
    ...state,
    suspendResume: {
      ...state.suspendResume,
      actionStatus: 'succeeded' as const,
    },
    // Patch nhanh status trên detail để UI phản hồi tức thì (sẽ được Refresh Detail đồng bộ ngay sau)
    load: state.load.detail
      ? {
          ...state.load,
          detail: { ...state.load.detail, status: response.status },
        }
      : state.load,
  })),

  on(ProcessInstanceDetailActions.suspendFailure, (state, { error }) => ({
    ...state,
    suspendResume: {
      ...state.suspendResume,
      actionStatus: 'failed' as const,
      actionError: error,
    },
  })),

  on(ProcessInstanceDetailActions.resume, (state) => ({
    ...state,
    suspendResume: {
      ...state.suspendResume,
      actionStatus: 'loading' as const,
      actionError: null,
      lastAction: 'resume' as const,
    },
  })),

  on(ProcessInstanceDetailActions.resumeSuccess, (state, { response }) => ({
    ...state,
    suspendResume: {
      ...state.suspendResume,
      actionStatus: 'succeeded' as const,
    },
    load: state.load.detail
      ? {
          ...state.load,
          detail: { ...state.load.detail, status: response.status },
        }
      : state.load,
  })),

  on(ProcessInstanceDetailActions.resumeFailure, (state, { error }) => ({
    ...state,
    suspendResume: {
      ...state.suspendResume,
      actionStatus: 'failed' as const,
      actionError: error,
    },
  })),

  on(ProcessInstanceDetailActions.resetSuspendResumeAction, (state) => ({
    ...state,
    suspendResume: {
      ...state.suspendResume,
      actionStatus: 'idle' as const,
      actionError: null,
    },
  })),

  // ==========================================================================
  // US-015: Terminate
  // ==========================================================================
  on(ProcessInstanceDetailActions.openTerminateModal, (state) => ({
    ...state,
    terminate: {
      modalOpen: true,
      actionStatus: 'idle' as const,
      actionError: null,
    },
  })),

  on(ProcessInstanceDetailActions.closeTerminateModal, (state) => ({
    ...state,
    terminate: { ...state.terminate, modalOpen: false },
  })),

  on(ProcessInstanceDetailActions.terminate, (state) => ({
    ...state,
    terminate: {
      ...state.terminate,
      actionStatus: 'loading' as const,
      actionError: null,
    },
  })),

  on(ProcessInstanceDetailActions.terminateSuccess, (state, { response }) => ({
    ...state,
    terminate: {
      ...state.terminate,
      actionStatus: 'succeeded' as const,
      modalOpen: false,
    },
    load: state.load.detail
      ? {
          ...state.load,
          detail: { ...state.load.detail, status: response.status },
        }
      : state.load,
  })),

  on(ProcessInstanceDetailActions.terminateFailure, (state, { error }) => ({
    ...state,
    terminate: {
      ...state.terminate,
      actionStatus: 'failed' as const,
      actionError: error,
    },
  })),

  on(ProcessInstanceDetailActions.resetTerminateAction, (state) => ({
    ...state,
    terminate: {
      ...state.terminate,
      actionStatus: 'idle' as const,
      actionError: null,
    },
  })),

  // ==========================================================================
  // US-017: Update Variable
  // ==========================================================================
  on(
    ProcessInstanceDetailActions.openUpdateVariableModal,
    (state, { variableName, scopeElementInstanceKey, variableType }) => ({
      ...state,
      updateVariable: {
        ...initialProcessInstanceDetailState.updateVariable,
        modalOpen: true,
        prefillVariableName: variableName ?? null,
        prefillScopeElementInstanceKey: scopeElementInstanceKey ?? null,
        prefillVariableType: variableType ?? null,
      },
    }),
  ),

  on(ProcessInstanceDetailActions.closeUpdateVariableModal, (state) => ({
    ...state,
    updateVariable: { ...state.updateVariable, modalOpen: false },
  })),

  on(ProcessInstanceDetailActions.updateVariable, (state) => ({
    ...state,
    updateVariable: {
      ...state.updateVariable,
      actionStatus: 'loading' as const,
      actionError: null,
    },
  })),

  on(ProcessInstanceDetailActions.updateVariableSuccess, (state) => ({
    ...state,
    updateVariable: {
      ...state.updateVariable,
      actionStatus: 'succeeded' as const,
      modalOpen: false,
    },
  })),

  on(ProcessInstanceDetailActions.updateVariableFailure, (state, { error }) => ({
    ...state,
    updateVariable: {
      ...state.updateVariable,
      actionStatus: 'failed' as const,
      actionError: error,
    },
  })),

  on(ProcessInstanceDetailActions.resetUpdateVariableAction, (state) => ({
    ...state,
    updateVariable: {
      ...state.updateVariable,
      actionStatus: 'idle' as const,
      actionError: null,
    },
  })),

  // ==========================================================================
  // US-018: Move Token
  // ==========================================================================
  on(
    ProcessInstanceDetailActions.openMoveTokenModal,
    (state, { fromElementInstanceKey, fromElementId, toElementId }) => ({
      ...state,
      moveToken: {
        ...initialProcessInstanceDetailState.moveToken,
        modalOpen: true,
        prefillFromElementInstanceKey: fromElementInstanceKey,
        prefillFromElementId: fromElementId,
        prefillToElementId: toElementId ?? null,
      },
    }),
  ),

  on(ProcessInstanceDetailActions.closeMoveTokenModal, (state) => ({
    ...state,
    moveToken: { ...state.moveToken, modalOpen: false },
  })),

  on(ProcessInstanceDetailActions.loadMovableTargetElements, (state) => ({
    ...state,
    moveToken: {
      ...state.moveToken,
      targetElementsStatus: 'loading' as const,
      targetElementsError: null,
    },
  })),

  on(ProcessInstanceDetailActions.loadMovableTargetElementsSuccess, (state, { elements }) => ({
    ...state,
    moveToken: {
      ...state.moveToken,
      targetElements: elements,
      targetElementsStatus: 'succeeded' as const,
    },
  })),

  on(ProcessInstanceDetailActions.loadMovableTargetElementsFailure, (state, { error }) => ({
    ...state,
    moveToken: {
      ...state.moveToken,
      targetElementsStatus: 'failed' as const,
      targetElementsError: error,
    },
  })),

  on(ProcessInstanceDetailActions.moveToken, (state) => ({
    ...state,
    moveToken: {
      ...state.moveToken,
      actionStatus: 'loading' as const,
      actionError: null,
    },
  })),

  on(ProcessInstanceDetailActions.moveTokenSuccess, (state) => ({
    ...state,
    moveToken: {
      ...state.moveToken,
      actionStatus: 'succeeded' as const,
      modalOpen: false,
    },
  })),

  on(ProcessInstanceDetailActions.moveTokenFailure, (state, { error }) => ({
    ...state,
    moveToken: {
      ...state.moveToken,
      actionStatus: 'failed' as const,
      actionError: error,
    },
  })),

  on(ProcessInstanceDetailActions.resetMoveTokenAction, (state) => ({
    ...state,
    moveToken: {
      ...state.moveToken,
      actionStatus: 'idle' as const,
      actionError: null,
    },
  })),

  // ==========================================================================
  // Reset toàn bộ state
  // ==========================================================================
  on(ProcessInstanceDetailActions.reset, () => ({
    ...initialProcessInstanceDetailState,
  })),

  // ==========================================================================
  // Realtime WS events
  // ==========================================================================
  on(ProcessInstanceDetailActions.realtimeConnectionChanged, (state, { connected }) => ({
    ...state,
    realtime: { ...state.realtime, connected },
  })),

  on(ProcessInstanceDetailActions.realtimeElementActivated, (state, { elementId, elementName, elementType }) => {
    const active = new Set(state.realtime.activeElementIds);
    active.add(elementId);
    const completed = new Set(state.realtime.completedElementIds);
    completed.delete(elementId);
    const terminated = new Set(state.realtime.terminatedElementIds);
    terminated.delete(elementId);

    const elementMeta = new Map(state.realtime.elementMeta);
    if (elementName || elementType) {
      elementMeta.set(elementId, { name: elementName ?? null, type: elementType ?? null });
    }

    return {
      ...state,
      realtime: {
        ...state.realtime,
        activeElementIds: active,
        completedElementIds: completed,
        terminatedElementIds: terminated,
        elementMeta,
      },
    };
  }),

  on(
    ProcessInstanceDetailActions.realtimeElementCompleted,
    (state, { elementId, elementName, elementType, state: endState }) => {
      const active = new Set(state.realtime.activeElementIds);
      active.delete(elementId);
      const completed = new Set(state.realtime.completedElementIds);
      const terminated = new Set(state.realtime.terminatedElementIds);
      const flashing = new Set(state.realtime.flashingElementIds);

      if (endState === 'completed') {
        completed.add(elementId);
        terminated.delete(elementId);
        flashing.add(elementId);
      } else {
        terminated.add(elementId);
        completed.delete(elementId);
      }

      const elementMeta = new Map(state.realtime.elementMeta);
      if (elementName || elementType) {
        elementMeta.set(elementId, { name: elementName ?? null, type: elementType ?? null });
      }

      return {
        ...state,
        realtime: {
          ...state.realtime,
          activeElementIds: active,
          completedElementIds: completed,
          terminatedElementIds: terminated,
          flashingElementIds: flashing,
          elementMeta,
        },
      };
    },
  ),

  on(ProcessInstanceDetailActions.realtimeClearFlash, (state, { elementId }) => {
    const flashing = new Set(state.realtime.flashingElementIds);
    flashing.delete(elementId);
    return {
      ...state,
      realtime: { ...state.realtime, flashingElementIds: flashing },
    };
  }),

  on(ProcessInstanceDetailActions.realtimeJobCompleted, (state, { event }) => {
    const recentJobs = new Map(state.realtime.recentJobs);
    const key = String(event.jobKey);
    recentJobs.set(key, event);
    return {
      ...state,
      realtime: { ...state.realtime, recentJobs },
    };
  }),

  on(ProcessInstanceDetailActions.realtimeVariableUpdated, (state, { event }) => {
    const latestVariables = new Map(state.realtime.latestVariables);
    latestVariables.set(event.variableName, event);
    return {
      ...state,
      realtime: { ...state.realtime, latestVariables },
    };
  }),

  on(ProcessInstanceDetailActions.realtimeIncidentOpened, (state, { event }) => {
    const incidentElementIds = new Set(state.realtime.incidentElementIds);
    if (event.elementId) {
      incidentElementIds.add(event.elementId);
    }
    return {
      ...state,
      realtime: {
        ...state.realtime,
        incidentElementIds,
        recentIncidents: [event, ...state.realtime.recentIncidents].slice(0, 50),
      },
    };
  }),

  on(ProcessInstanceDetailActions.realtimeReset, (state) => ({
    ...state,
    realtime: {
      ...initialRealtimeState,
      connected: state.realtime.connected,
    },
  })),

  // ==========================================================================
  // Element History (dùng cho Inspector)
  // ==========================================================================
  on(ProcessInstanceDetailActions.loadElementHistory, (state) => ({
    ...state,
    elementHistory: {
      ...state.elementHistory,
      status: 'loading' as const,
      error: null,
    },
  })),

  on(ProcessInstanceDetailActions.loadElementHistorySuccess, (state, { elements }) => ({
    ...state,
    elementHistory: {
      status: 'succeeded' as const,
      elements,
      error: null,
    },
  })),

  on(ProcessInstanceDetailActions.loadElementHistoryFailure, (state, { error }) => ({
    ...state,
    elementHistory: {
      ...state.elementHistory,
      status: 'failed' as const,
      error,
    },
  })),

  on(ProcessInstanceDetailActions.selectDiagramElement, (state, { elementId }) => ({
    ...state,
    selectedElementId: elementId,
  })),
);