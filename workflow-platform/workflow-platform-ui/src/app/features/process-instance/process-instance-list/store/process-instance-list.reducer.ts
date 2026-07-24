import { createReducer, on } from '@ngrx/store';
import {
  ProcessInstanceListState,
  initialProcessInstanceListState,
} from '../types/process-instance-list.state';
import { ProcessInstanceListActions } from './process-instance-list.action';

export const processInstanceListReducer = createReducer(
  initialProcessInstanceListState,

  // ==========================================================================
  // US-012: Load & Filter danh sách
  // ==========================================================================
  on(ProcessInstanceListActions.loadList, (state, { filter }) => ({
    ...state,
    list: { ...state.list, status: 'loading' as const, error: null },
    lastFilter: filter,
    controls: {
      ...state.controls,
      currentPage: filter.page ?? state.controls.currentPage,
      pageSize: filter.pageSize ?? state.controls.pageSize,
      sortBy: filter.sortBy ?? state.controls.sortBy,
      sortDir: (filter.sortDir as 'asc' | 'desc') ?? state.controls.sortDir,
    },
  })),

  on(ProcessInstanceListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    list: {
      ...state.list,
      status: 'succeeded' as const,
      items: response.data || [],
      pagination: response.pagination || null,
      error: null,
    },
  })),

  on(ProcessInstanceListActions.loadListFailure, (state, { error }) => ({
    ...state,
    list: { ...state.list, status: 'failed' as const, error },
  })),

  // Refresh List — reducer không đổi state; effect sẽ dispatch loadList
  on(ProcessInstanceListActions.refreshList, (state) => state),

  // Change Page / PageSize / Sort — cập nhật controls; effect sẽ trigger loadList
  on(ProcessInstanceListActions.changePage, (state, { page }) => ({
    ...state,
    controls: { ...state.controls, currentPage: page },
  })),

  on(ProcessInstanceListActions.changePageSize, (state, { pageSize }) => ({
    ...state,
    controls: { ...state.controls, pageSize, currentPage: 1 },
  })),

  on(ProcessInstanceListActions.changeSort, (state, { sortBy, sortDir }) => ({
    ...state,
    controls: { ...state.controls, sortBy, sortDir },
  })),

  // Apply / Reset Filter — reducer chỉ cập nhật controls; effect sẽ dispatch loadList
  on(ProcessInstanceListActions.applyFilter, (state) => ({
    ...state,
    controls: { ...state.controls, currentPage: 1 },
  })),

  on(ProcessInstanceListActions.resetFilter, (state) => ({
    ...state,
    controls: {
      ...initialProcessInstanceListState.controls,
    },
    lastFilter: null,
  })),

  // ==========================================================================
  // Lookup: Active Process Definitions
  // ==========================================================================
  on(ProcessInstanceListActions.loadActiveProcessDefinitions, (state) => ({
    ...state,
    lookup: {
      ...state.lookup,
      processDefinitionsStatus: 'loading' as const,
      processDefinitionsError: null,
    },
  })),

  on(
    ProcessInstanceListActions.loadActiveProcessDefinitionsSuccess,
    (state, { items }) => ({
      ...state,
      lookup: {
        ...state.lookup,
        processDefinitions: items,
        processDefinitionsStatus: 'succeeded' as const,
      },
    })
  ),

  on(
    ProcessInstanceListActions.loadActiveProcessDefinitionsFailure,
    (state, { error }) => ({
      ...state,
      lookup: {
        ...state.lookup,
        processDefinitionsStatus: 'failed' as const,
        processDefinitionsError: error,
      },
    })
  ),

  // ==========================================================================
  // Lookup: Active Services
  // ==========================================================================
  on(ProcessInstanceListActions.loadActiveServices, (state) => ({
    ...state,
    lookup: {
      ...state.lookup,
      servicesStatus: 'loading' as const,
      servicesError: null,
    },
  })),

  on(ProcessInstanceListActions.loadActiveServicesSuccess, (state, { items }) => ({
    ...state,
    lookup: {
      ...state.lookup,
      services: items,
      servicesStatus: 'succeeded' as const,
    },
  })),

  on(ProcessInstanceListActions.loadActiveServicesFailure, (state, { error }) => ({
    ...state,
    lookup: {
      ...state.lookup,
      servicesStatus: 'failed' as const,
      servicesError: error,
    },
  })),

  // ==========================================================================
  // Lookup: Check Process Key Exists
  // ==========================================================================
  on(
    ProcessInstanceListActions.checkProcessKeyExists,
    (state, { processKey }) => ({
      ...state,
      lookup: {
        ...state.lookup,
        processKeyExistsCheckingKey: processKey,
        processKeyExistsError: null,
      },
    })
  ),

  on(
    ProcessInstanceListActions.checkProcessKeyExistsSuccess,
    (state, { processKey, exists }) => ({
      ...state,
      lookup: {
        ...state.lookup,
        processKeyExistsCheckingKey: null,
        processKeyExistsCache: {
          ...state.lookup.processKeyExistsCache,
          exists,
        },
      },
    })
  ),

  on(
    ProcessInstanceListActions.checkProcessKeyExistsFailure,
    (state, { error }) => ({
      ...state,
      lookup: {
        ...state.lookup,
        processKeyExistsCheckingKey: null,
        processKeyExistsError: error,
      },
    })
  ),

  // ==========================================================================
  // US-011: Start Instance
  // ==========================================================================
  on(ProcessInstanceListActions.openStartModal, (state) => ({
    ...state,
    startInstance: {
      ...state.startInstance,
      modalOpen: true,
      actionStatus: 'idle' as const,
      actionError: null,
      lastCreatedInstanceId: null,
    },
  })),

  on(ProcessInstanceListActions.closeStartModal, (state) => ({
    ...state,
    startInstance: { ...state.startInstance, modalOpen: false },
  })),

  on(ProcessInstanceListActions.startInstance, (state) => ({
    ...state,
    startInstance: {
      ...state.startInstance,
      actionStatus: 'loading' as const,
      actionError: null,
    },
  })),

  on(ProcessInstanceListActions.startInstanceSuccess, (state, { response }) => ({
    ...state,
    startInstance: {
      ...state.startInstance,
      actionStatus: 'succeeded' as const,
      modalOpen: false,
      lastCreatedInstanceId: response.instanceId ?? null,
    },
  })),

  on(ProcessInstanceListActions.startInstanceFailure, (state, { error }) => ({
    ...state,
    startInstance: {
      ...state.startInstance,
      actionStatus: 'failed' as const,
      actionError: error,
      // giữ modalOpen = true để user thấy lỗi
    },
  })),

  on(ProcessInstanceListActions.resetStartAction, (state) => ({
    ...state,
    startInstance: {
      ...state.startInstance,
      actionStatus: 'idle' as const,
      actionError: null,
    },
  })),

  // ==========================================================================
  // US-015 Mở rộng: Bulk Terminate
  // ==========================================================================
  on(ProcessInstanceListActions.openBulkTerminateModal, (state) => ({
    ...state,
    bulkTerminate: {
      ...initialProcessInstanceListState.bulkTerminate,
      modalOpen: true,
    },
  })),

  on(ProcessInstanceListActions.closeBulkTerminateModal, (state) => ({
    ...state,
    bulkTerminate: { ...state.bulkTerminate, modalOpen: false },
  })),

  on(ProcessInstanceListActions.previewBulkTerminateMatchCount, (state) => ({
    ...state,
    bulkTerminate: {
      ...state.bulkTerminate,
      previewStatus: 'loading' as const,
      previewError: null,
    },
  })),

  on(
    ProcessInstanceListActions.previewBulkTerminateMatchCountSuccess,
    (state, { matchedCount }) => ({
      ...state,
      bulkTerminate: {
        ...state.bulkTerminate,
        previewStatus: 'succeeded' as const,
        previewMatchedCount: matchedCount,
      },
    })
  ),

  on(
    ProcessInstanceListActions.previewBulkTerminateMatchCountFailure,
    (state, { error }) => ({
      ...state,
      bulkTerminate: {
        ...state.bulkTerminate,
        previewStatus: 'failed' as const,
        previewError: error,
      },
    })
  ),

  on(ProcessInstanceListActions.bulkTerminate, (state) => ({
    ...state,
    bulkTerminate: {
      ...state.bulkTerminate,
      actionStatus: 'loading' as const,
      actionError: null,
      syncResult: null,
      asyncBackgroundJobId: null,
    },
  })),

  on(
    ProcessInstanceListActions.bulkTerminateSyncSuccess,
    (state, { matchedCount, affectedCount, failedCount }) => ({
      ...state,
      bulkTerminate: {
        ...state.bulkTerminate,
        actionStatus: 'succeeded' as const,
        syncResult: { matchedCount, affectedCount, failedCount },
      },
    })
  ),

  on(
    ProcessInstanceListActions.bulkTerminateAsyncAccepted,
    (state, { matchedCount, backgroundJobId }) => ({
      ...state,
      bulkTerminate: {
        ...state.bulkTerminate,
        actionStatus: 'succeeded' as const,
        modalOpen: false,
        asyncBackgroundJobId: backgroundJobId,
        previewMatchedCount: matchedCount,
      },
    })
  ),

  on(ProcessInstanceListActions.bulkTerminateFailure, (state, { error }) => ({
    ...state,
    bulkTerminate: {
      ...state.bulkTerminate,
      actionStatus: 'failed' as const,
      actionError: error,
    },
  })),

  on(ProcessInstanceListActions.resetBulkTerminateAction, (state) => ({
    ...state,
    bulkTerminate: {
      ...state.bulkTerminate,
      actionStatus: 'idle' as const,
      actionError: null,
      syncResult: null,
    },
  })),

  // ==========================================================================
  // US-015 MR/S2: Bulk Tracking Modal
  // ==========================================================================
  on(
    ProcessInstanceListActions.openBulkTrackingModal,
    (state, { backgroundJobId }) => ({
      ...state,
      bulkTracking: {
        ...initialProcessInstanceListState.bulkTracking,
        modalOpen: true,
        backgroundJobId,
      },
    })
  ),

  on(ProcessInstanceListActions.closeBulkTrackingModal, (state) => ({
    ...state,
    bulkTracking: {
      ...state.bulkTracking,
      modalOpen: false,
      polling: false,
    },
  })),

  on(ProcessInstanceListActions.startPollingBackgroundJob, (state) => ({
    ...state,
    bulkTracking: { ...state.bulkTracking, polling: true },
  })),

  on(ProcessInstanceListActions.stopPollingBackgroundJob, (state) => ({
    ...state,
    bulkTracking: { ...state.bulkTracking, polling: false },
  })),

  on(ProcessInstanceListActions.pollBackgroundJob, (state) => state),

  on(
    ProcessInstanceListActions.pollBackgroundJobSuccess,
    (state, payload) => ({
      ...state,
      bulkTracking: {
        ...state.bulkTracking,
        jobStatus: payload.status,
        matchedCount: payload.matchedCount,
        affectedCount: payload.affectedCount,
        failedCount: payload.failedCount,
        progress: payload.progress,
        errorMessage: payload.errorMessage ?? null,
        pollError: null,
        polling:
          payload.status === 'completed' || payload.status === 'failed'
            ? false
            : state.bulkTracking.polling,
      },
    })
  ),

  on(ProcessInstanceListActions.pollBackgroundJobFailure, (state, { error }) => ({
    ...state,
    bulkTracking: { ...state.bulkTracking, pollError: error },
  })),

  on(ProcessInstanceListActions.downloadBulkJobLog, (state) => ({
    ...state,
    bulkTracking: {
      ...state.bulkTracking,
      downloadLogStatus: 'loading' as const,
      downloadLogError: null,
    },
  })),

  on(ProcessInstanceListActions.downloadBulkJobLogSuccess, (state) => ({
    ...state,
    bulkTracking: {
      ...state.bulkTracking,
      downloadLogStatus: 'succeeded' as const,
    },
  })),

  on(
    ProcessInstanceListActions.downloadBulkJobLogFailure,
    (state, { error }) => ({
      ...state,
      bulkTracking: {
        ...state.bulkTracking,
        downloadLogStatus: 'failed' as const,
        downloadLogError: error,
      },
    })
  ),

  // ==========================================================================
  // Export CSV
  // ==========================================================================
  on(ProcessInstanceListActions.exportListCSV, (state) => ({
    ...state,
    exportCsv: { ...state.exportCsv, status: 'loading' as const, error: null },
  })),

  on(
    ProcessInstanceListActions.exportListCSVSuccess,
    (state, { fileName }) => ({
      ...state,
      exportCsv: {
        ...state.exportCsv,
        status: 'succeeded' as const,
        lastFileName: fileName,
      },
    })
  ),

  on(ProcessInstanceListActions.exportListCSVFailure, (state, { error }) => ({
    ...state,
    exportCsv: { ...state.exportCsv, status: 'failed' as const, error },
  })),

  // ==========================================================================
  // Reset toàn bộ state
  // ==========================================================================
  on(ProcessInstanceListActions.reset, () => ({
    ...initialProcessInstanceListState,
  }))
);